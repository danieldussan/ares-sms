package app.aresbot.sms

import app.aresbot.sms.wifi.MAX_RETRIES
import app.aresbot.sms.wifi.nextAttempt
import app.aresbot.sms.wifi.schedulesOnBroadcast
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WifiRulesTest {
    private val boot = "android.intent.action.BOOT_COMPLETED"

    @Test
    fun `only a boot with the permission schedules the job`() {
        assertTrue(schedulesOnBroadcast(boot, granted = true))
        assertFalse(schedulesOnBroadcast(boot, granted = false))
        assertFalse(schedulesOnBroadcast(null, granted = true))
        assertFalse(schedulesOnBroadcast("android.intent.action.MAIN", granted = true))
    }

    @Test
    fun `it retries only while the system turns wireless debugging off`() {
        assertEquals(1, nextAttempt(granted = true, stillOn = false, attempt = 0))
        assertNull(nextAttempt(granted = true, stillOn = true, attempt = 0))
        assertNull(nextAttempt(granted = false, stillOn = false, attempt = 0))
    }

    @Test
    fun `it gives up after five retries`() {
        assertEquals(5, MAX_RETRIES)
        assertEquals(5, nextAttempt(granted = true, stillOn = false, attempt = 4))
        assertNull(nextAttempt(granted = true, stillOn = false, attempt = 5))
    }
}
