package app.aresbot.sms

import app.aresbot.sms.forward.PhoneState
import app.aresbot.sms.forward.Status
import app.aresbot.sms.forward.linkCode
import app.aresbot.sms.forward.linkCodeInput
import app.aresbot.sms.forward.numberFor
import app.aresbot.sms.forward.oldestIds
import app.aresbot.sms.forward.phoneState
import app.aresbot.sms.forward.statusAtArrival
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ForwardingTest {
    private val numbers = mapOf(7 to "+573000000001", 9 to "+573000000002", 11 to "+573000000003")
    private val active = listOf(7, 9)

    @Test
    fun `each SIM gives its own number`() {
        assertEquals("+573000000001", numberFor(7, active, numbers::get))
        assertEquals("+573000000002", numberFor(9, active, numbers::get))
    }

    @Test
    fun `a SIM that is not in the phone has no number`() {
        assertNull(numberFor(11, active, numbers::get))
        assertNull(numberFor(-1, active, numbers::get))
    }

    @Test
    fun `only a known SIM with a number waits to be sent`() {
        assertEquals(Status.PENDING, statusAtArrival(true, 7, active, numbers::get))
        assertEquals(Status.OFF, statusAtArrival(false, 7, active, numbers::get))
        assertEquals(Status.UNKNOWN_SIM, statusAtArrival(true, -1, active, numbers::get))
        assertEquals(Status.NO_NUMBER, statusAtArrival(true, 7, active) { null })
    }

    @Test
    fun `the state has the numbers of the SIMs in the phone`() {
        assertEquals(
            PhoneState(true, listOf("+573000000001", "+573000000002")),
            phoneState(true, active, numbers::get),
        )
        assertEquals(PhoneState(false, emptyList()), phoneState(false, listOf(8), numbers::get))
        assertEquals(4, phoneState(true, (1..6).toList()) { "+57300000000$it" }.numbers.size)
    }

    @Test
    fun `only the newest results are kept`() {
        assertEquals(listOf(1L, 2L), oldestIds(listOf(3L, 1L, 4L, 2L), keep = 2))
        assertEquals(emptyList<Long>(), oldestIds(listOf(1L), keep = 2))
    }

    @Test
    fun `a typed or pasted link code is cleaned`() {
        assertEquals("ABCD-EFGH", linkCodeInput(" abcd-efgh \n"))
        assertEquals("ABCDEFGH", linkCode("abcd-efgh"))
        assertEquals("ABCDEFGH", linkCode("ABCD EFGH"))
        assertNull(linkCode("ABCD-EF"))
    }
}
