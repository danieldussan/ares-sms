package app.aresbot.sms

import app.aresbot.sms.wifi.MAX_RETRIES
import app.aresbot.sms.wifi.nextAttempt
import app.aresbot.sms.wifi.rechecks
import app.aresbot.sms.wifi.schedulesOnBroadcast
import app.aresbot.sms.wifi.triesConnection
import app.aresbot.sms.wifi.watchesOnBroadcast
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

    @Test
    fun `the setting is watched from a boot or from the computer's broadcast`() {
        assertTrue(watchesOnBroadcast(boot, granted = true))
        assertTrue(watchesOnBroadcast(null, granted = true))
        assertFalse(watchesOnBroadcast(boot, granted = false))
        assertFalse(watchesOnBroadcast(null, granted = false))
        assertFalse(watchesOnBroadcast("android.intent.action.MAIN", granted = true))
    }

    private fun tries(
        granted: Boolean = true,
        isOn: Boolean = false,
        wifi: Long? = 2,
        tried: Long? = 1,
        rearmScheduled: Boolean = false,
    ) = triesConnection(granted, isOn, wifi, tried, rearmScheduled)

    @Test
    fun `a new Wi-Fi connection with wireless debugging off is tried`() {
        assertTrue(tries())
        assertTrue(tries(tried = null))
    }

    @Test
    fun `nothing is tried without the permission, with it on, or without Wi-Fi`() {
        assertFalse(tries(granted = false))
        assertFalse(tries(isOn = true))
        assertFalse(tries(wifi = null))
        assertFalse(tries(wifi = null, tried = null))
    }

    @Test
    fun `a connection is tried only once`() {
        assertFalse(tries(wifi = 1, tried = 1))
    }

    @Test
    fun `a job already scheduled is not replaced`() {
        assertFalse(tries(rearmScheduled = true))
    }

    // Arriving at an allowed Wi-Fi with it already off changes no setting, so nothing else would run.
    @Test
    fun `while it is off the Wi-Fi is looked at again`() {
        assertTrue(rechecks(granted = true, isOn = false))
        assertFalse(rechecks(granted = true, isOn = true))
        assertFalse(rechecks(granted = false, isOn = false))
    }
}
