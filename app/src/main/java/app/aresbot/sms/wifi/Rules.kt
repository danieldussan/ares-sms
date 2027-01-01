package app.aresbot.sms.wifi

private const val BOOT = "android.intent.action.BOOT_COMPLETED"

/** How many times the job runs again after the system turns wireless debugging back off. */
const val MAX_RETRIES = 5

/** The computer's broadcast has no action; it must work right after setup, without a restart. */
fun watchesOnBroadcast(action: String?, granted: Boolean): Boolean =
    granted && (action == null || action == BOOT)

/**
 * Whether a change of the setting is worth one try. [wifi] and [tried] identify Wi-Fi connections.
 * Once per connection: on a network that was never allowed, Android asks the user and turns it off
 * again, which would loop. A job already scheduled is left alone, as scheduling replaces it.
 */
fun triesConnection(granted: Boolean, isOn: Boolean, wifi: Long?, tried: Long?, rearmScheduled: Boolean): Boolean =
    granted && !isOn && !rearmScheduled && wifi != null && wifi != tried

/** Whether to look at the Wi-Fi again later. With it on, its turning off is what wakes the app. */
fun rechecks(granted: Boolean, isOn: Boolean): Boolean = granted && !isOn

/** Any other broadcast only takes the app out of Android's "stopped" state. */
fun schedulesOnBroadcast(action: String?, granted: Boolean): Boolean = granted && action == BOOT

/** The number of the next retry, or null when there is nothing left to do. */
fun nextAttempt(granted: Boolean, stillOn: Boolean, attempt: Int): Int? =
    if (granted && !stillOn && attempt < MAX_RETRIES) attempt + 1 else null
