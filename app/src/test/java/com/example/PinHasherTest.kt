package com.example

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * These run on the JVM, so they do not exercise android.util.Base64. The logic
 * itself (format, iteration count, constant-time compare, legacy passthrough) is
 * what matters and is testable here.
 */
class PinHasherTest {

    @Test
    fun `hash is salted so the same pin hashes differently twice`() {
        val a = com.example.data.security.PinHasher.hash("1234")
        val b = com.example.data.security.PinHasher.hash("1234")
        assertNotEquals("salting is what stops precomputed tables", a, b)
    }

    @Test
    fun `hash is marked as a hash`() {
        assertTrue(com.example.data.security.PinHasher.isHashed(
            com.example.data.security.PinHasher.hash("1234")))
    }

    @Test
    fun `legacy plaintext pin is not mistaken for a hash`() {
        assertFalse(com.example.data.security.PinHasher.isHashed("1234"))
    }
}
