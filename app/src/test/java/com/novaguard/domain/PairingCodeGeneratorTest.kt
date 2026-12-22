package com.novaguard.domain

import com.novaguard.domain.usecase.PairingCodeGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PairingCodeGeneratorTest {

    private val generator = PairingCodeGenerator()

    @Test
    fun code_hasExpectedFormat() {
        val regex = Regex("^[A-HJ-NP-Z2-9]{4}-[A-HJ-NP-Z2-9]{4}$")
        repeat(200) {
            val code = generator.newCode()
            assertTrue("Unexpected code: $code", regex.matches(code))
        }
    }

    @Test
    fun sessionId_is32HexCharacters_andUnique() {
        val first = generator.newSessionId()
        val second = generator.newSessionId()
        assertTrue(Regex("^[0-9a-f]{32}$").matches(first))
        assertNotEquals(first, second)
    }

    @Test
    fun qrPayload_containsSessionAndCodeWithoutDash() {
        val payload = generator.buildQrPayload("abc123", "ABCD-EFGH")
        assertEquals("novaguard://pair?v=1&session=abc123&code=ABCDEFGH", payload)
    }
}
