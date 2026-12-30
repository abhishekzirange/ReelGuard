package com.reelguard.app

import com.reelguard.app.core.security.PinHasher
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinHasherTest {

    @Test
    fun `validateFormat accepts 4 to 6 numeric digits only`() {
        assertTrue(PinHasher.validateFormat("1234") is PinHasher.ValidationResult.Valid)
        assertTrue(PinHasher.validateFormat("12345") is PinHasher.ValidationResult.Valid)
        assertTrue(PinHasher.validateFormat("987654") is PinHasher.ValidationResult.Valid)

        assertTrue(PinHasher.validateFormat("123") is PinHasher.ValidationResult.Invalid)
        assertTrue(PinHasher.validateFormat("1234567") is PinHasher.ValidationResult.Invalid)
        assertTrue(PinHasher.validateFormat("12ab") is PinHasher.ValidationResult.Invalid)
        assertTrue(PinHasher.validateFormat("") is PinHasher.ValidationResult.Invalid)
    }

    @Test
    fun `hash produces unique salted output and verifies correctly`() {
        val h1 = PinHasher.hash("4821", iterations = 20_000)
        val h2 = PinHasher.hash("4821", iterations = 20_000)

        assertNotEquals(h1, h2)
        assertFalse(h1.contains("4821"))
        assertTrue(PinHasher.verify("4821", h1))
        assertTrue(PinHasher.verify("4821", h2))
        assertFalse(PinHasher.verify("4822", h1))
        assertFalse(PinHasher.verify("", h1))
        assertFalse(PinHasher.verify("4821", "corrupted"))
    }

    @Test
    fun `trusted person PIN must differ from primary PIN`() {
        val userHash = PinHasher.hash("2468", iterations = 10_000)
        assertTrue(PinHasher.validateTrustedPin("2468", userHash) is PinHasher.ValidationResult.Invalid)
        assertTrue(PinHasher.validateTrustedPin("1357", userHash) is PinHasher.ValidationResult.Valid)
    }

    @Test
    fun `canOverrideToday enforces daily cap`() {
        assertTrue(PinHasher.canOverrideToday(0, 3))
        assertTrue(PinHasher.canOverrideToday(2, 3))
        assertFalse(PinHasher.canOverrideToday(3, 3))
        assertFalse(PinHasher.canOverrideToday(0, 0))
    }
}
