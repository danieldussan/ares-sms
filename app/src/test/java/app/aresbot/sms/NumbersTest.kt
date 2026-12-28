package app.aresbot.sms

import app.aresbot.sms.sms.normalizeNumber
import app.aresbot.sms.sms.numberFromReply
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
    fun `the operator reply gives one Colombian mobile number`() {
        assertEquals("+573001234567", numberFromReply("Tu numero es 3001234567."))
        assertEquals("+573001234567", numberFromReply("Linea: +57 3001234567"))
        assertEquals("+573001234567", numberFromReply("573001234567"))
    }

    @Test
    fun `a reply without exactly one number is not guessed`() {
        assertNull(numberFromReply("Servicio no disponible"))
        assertNull(numberFromReply("Tu saldo es 3000"))
        assertNull(numberFromReply("30012345678901"))
        assertNull(numberFromReply("3001234567 o 3109876543"))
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
