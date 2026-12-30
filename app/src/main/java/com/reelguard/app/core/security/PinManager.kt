package com.reelguard.app.core.security

import com.reelguard.app.data.prefs.PreferencesRepository

/**
 * Coordinates PIN setup, Keystore AES-GCM encryption, PBKDF2 hashing, and Trusted Person PIN mode.
 */
class PinManager(
    private val prefs: PreferencesRepository,
    private val cipher: KeystoreCipher = KeystoreCipher()
) {
    sealed class PinResult {
        data object Success : PinResult()
        data class Error(val message: String) : PinResult()
    }

    enum class PinRole { USER, TRUSTED, ANY_AUTHORIZED }

    suspend fun hasUserPin(): Boolean = prefs.current().hasUserPin

    suspend fun hasTrustedPin(): Boolean = prefs.current().hasTrustedPin

    suspend fun setUserPin(pin: String): PinResult {
        val validation = PinHasher.validateFormat(pin)
        if (validation is PinHasher.ValidationResult.Invalid) {
            return PinResult.Error(validation.message)
        }
        // If trusted PIN exists, ensure new user PIN differs from it.
        val existingTrustedHash = decryptStored(prefs.current().trustedPinCiphertext)
        if (!existingTrustedHash.isNullOrBlank() && PinHasher.verify(pin, existingTrustedHash)) {
            return PinResult.Error("Your PIN must be different from the trusted person's PIN.")
        }
        val hashed = PinHasher.hash(pin)
        val encrypted = cipher.encrypt(hashed)
        prefs.setUserPinEncrypted(encrypted)
        return PinResult.Success
    }

    suspend fun setTrustedPin(trustedPin: String): PinResult {
        val currentUserHash = decryptStored(prefs.current().userPinCiphertext)
        val validation = PinHasher.validateTrustedPin(trustedPin, currentUserHash)
        if (validation is PinHasher.ValidationResult.Invalid) {
            return PinResult.Error(validation.message)
        }
        val hashed = PinHasher.hash(trustedPin)
        val encrypted = cipher.encrypt(hashed)
        prefs.setTrustedPinEncrypted(encrypted)
        prefs.setTrustedPinMode(true)
        return PinResult.Success
    }

    suspend fun removeTrustedPin() {
        prefs.setTrustedPinEncrypted("")
        prefs.setTrustedPinMode(false)
    }

    /**
     * Verifies a PIN for limit overrides. When Trusted Person Mode is enabled and configured,
     * ONLY the trusted person's PIN authorizes the override.
     * Returns pair of (isValid, usedTrustedPin).
     */
    suspend fun verifyForOverride(pin: String): Pair<Boolean, Boolean> {
        val p = prefs.current()
        if (p.trustedPinModeEnabled && p.hasTrustedPin) {
            val trustedHash = decryptStored(p.trustedPinCiphertext)
            val ok = trustedHash != null && PinHasher.verify(pin, trustedHash)
            return ok to ok
        }
        val userHash = decryptStored(p.userPinCiphertext)
        val ok = userHash != null && PinHasher.verify(pin, userHash)
        return ok to false
    }

    /**
     * Verifies a PIN for changing locked settings. If Trusted Person Mode is active and configured,
     * requires trusted PIN; otherwise accepts user PIN.
     */
    suspend fun verifyForSettingsChange(pin: String): Boolean {
        val p = prefs.current()
        if (!p.lockedModeEnabled && !p.hasUserPin) return true
        if (p.trustedPinModeEnabled && p.hasTrustedPin) {
            val trustedHash = decryptStored(p.trustedPinCiphertext)
            return trustedHash != null && PinHasher.verify(pin, trustedHash)
        }
        val userHash = decryptStored(p.userPinCiphertext)
        return userHash != null && PinHasher.verify(pin, userHash)
    }

    suspend fun verifyUserPin(pin: String): Boolean {
        val hash = decryptStored(prefs.current().userPinCiphertext) ?: return false
        return PinHasher.verify(pin, hash)
    }

    suspend fun verifyTrustedPin(pin: String): Boolean {
        val hash = decryptStored(prefs.current().trustedPinCiphertext) ?: return false
        return PinHasher.verify(pin, hash)
    }

    private fun decryptStored(ciphertext: String): String? {
        if (ciphertext.isBlank()) return null
        return cipher.decrypt(ciphertext)
    }
}
