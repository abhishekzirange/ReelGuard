package com.reelguard.app.core.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Pure JVM PBKDF2WithHmacSHA256 PIN hashing & validation helper.
 * The plaintext PIN is never persisted or logged.
 */
object PinHasher {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val DELIMITER = ":"

    sealed class ValidationResult {
        data object Valid : ValidationResult()
        data class Invalid(val message: String) : ValidationResult()
    }

    fun validateFormat(pin: String): ValidationResult {
        if (pin.length !in 4..6) {
            return ValidationResult.Invalid("PIN must be between 4 and 6 digits.")
        }
        if (!pin.all { it.isDigit() }) {
            return ValidationResult.Invalid("PIN must contain only numeric digits (0-9).")
        }
        return ValidationResult.Valid
    }

    fun validateTrustedPin(trustedPin: String, existingUserPinHash: String?): ValidationResult {
        val fmt = validateFormat(trustedPin)
        if (fmt is ValidationResult.Invalid) return fmt
        if (!existingUserPinHash.isNullOrBlank() && verify(trustedPin, existingUserPinHash)) {
            return ValidationResult.Invalid("Trusted person's PIN must be different from your normal PIN.")
        }
        return ValidationResult.Valid
    }

    fun hash(pin: String, iterations: Int = ITERATIONS): String {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val derived = deriveKey(pin, salt, iterations)
        val encoder = Base64.getEncoder()
        return listOf(
            iterations.toString(),
            encoder.encodeToString(salt),
            encoder.encodeToString(derived)
        ).joinToString(DELIMITER)
    }

    fun verify(pin: String, encodedHash: String): Boolean {
        if (pin.isEmpty() || encodedHash.isBlank()) return false
        val parts = encodedHash.split(DELIMITER)
        if (parts.size != 3) return false
        return try {
            val iterations = parts[0].toInt()
            val decoder = Base64.getDecoder()
            val salt = decoder.decode(parts[1])
            val expected = decoder.decode(parts[2])
            val actual = deriveKey(pin, salt, iterations)
            MessageDigest.isEqual(expected, actual)
        } catch (_: Exception) {
            false
        }
    }

    fun canOverrideToday(overridesUsedToday: Int, maxOverridesPerDay: Int): Boolean {
        if (maxOverridesPerDay <= 0) return false
        return overridesUsedToday < maxOverridesPerDay
    }

    private fun deriveKey(pin: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
