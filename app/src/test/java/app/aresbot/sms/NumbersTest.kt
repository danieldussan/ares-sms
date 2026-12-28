package app.aresbot.sms

import app.aresbot.sms.sms.normalizeNumber
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NumbersTest {
    @Test
    fun `spaces, dashes and brackets are removed`() {
        assertEquals("+573001234567", normalizeNumber(" +57 (300) 123-4567 "))
        assertEquals("+573001234567", normalizeNumber("+57[300]{123}4567"))
    }

    @Test
    fun `length limits follow E164`() {
        assertEquals("+1234567", normalizeNumber("+1234567"))
        assertEquals("+123456789012345", normalizeNumber("+123456789012345"))
        assertNull(normalizeNumber("+123456"))
        assertNull(normalizeNumber("+1234567890123456"))
    }

    @Test
    fun `numbers without country code or with letters are rejected`() {
        assertNull(normalizeNumber("3001234567"))
        assertNull(normalizeNumber("+0573001234567"))
        assertNull(normalizeNumber("+57300abc4567"))
        assertNull(normalizeNumber("++573001234567"))
        assertNull(normalizeNumber(""))
    }
}
