package app.aresbot.sms

import app.aresbot.sms.sms.Part
import app.aresbot.sms.sms.UNKNOWN_SUBSCRIPTION
import app.aresbot.sms.sms.join
import app.aresbot.sms.sms.subscriptionIdOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IncomingTest {
    @Test
    fun `parts are joined in order`() {
        val incoming = join(
            listOf(Part("+573001234567", "uno "), Part("+573001234567", "dos "), Part("+573001234567", "tres")),
        )

        assertEquals("+573001234567", incoming.sender)
        assertEquals("uno dos tres", incoming.body)
    }

    @Test
    fun `an SMS without body or sender does not crash`() {
        val incoming = join(listOf(Part(null, null)))

        assertNull(incoming.sender)
        assertEquals("", incoming.body)
        assertEquals("", join(emptyList()).body)
    }

    private val slotToSubscription = mapOf(0 to 7, 1 to 9)

    private fun subscription(vararg extras: Pair<String, Any>) =
        subscriptionIdOf(mapOf(*extras)::get, slotToSubscription)

    @Test
    fun `the subscription extra wins over the slot`() {
        assertEquals(9, subscription("subscription" to 9, "slot" to 0))
        assertEquals(7, subscription("android.telephony.extra.SUBSCRIPTION_INDEX" to 7))
    }

    @Test
    fun `a slot extra is mapped to its subscription`() {
        assertEquals(9, subscription("android.telephony.extra.SLOT_INDEX" to 1))
        assertEquals(7, subscription("phone" to 0))
        assertEquals(9, subscription("simSlot" to "1"))
    }

    @Test
    fun `an unreadable SIM stays unknown`() {
        assertEquals(UNKNOWN_SUBSCRIPTION, subscription())
        assertEquals(UNKNOWN_SUBSCRIPTION, subscription("slot" to 5))
        assertEquals(UNKNOWN_SUBSCRIPTION, subscription("subscription" to -1))
        assertEquals(UNKNOWN_SUBSCRIPTION, subscription("slot" to "x"))
    }
}
