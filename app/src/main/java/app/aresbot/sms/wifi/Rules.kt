package app.aresbot.sms.wifi

private const val BOOT = "android.intent.action.BOOT_COMPLETED"

/** How many times the job runs again after the system turns wireless debugging back off. */
const val MAX_RETRIES = 5

/** Any other broadcast only takes the app out of Android's "stopped" state. */
fun schedulesOnBroadcast(action: String?, granted: Boolean): Boolean = granted && action == BOOT

/** The number of the next retry, or null when there is nothing left to do. */
fun nextAttempt(granted: Boolean, stillOn: Boolean, attempt: Int): Int? =
    if (granted && !stillOn && attempt < MAX_RETRIES) attempt + 1 else null
