package app.aresbot.sms.wifi

import android.Manifest
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.PersistableBundle
import android.provider.Settings
import app.aresbot.sms.sms.hasPermission

private const val JOB_ID = 1_000_000 // Far from the ids WorkManager counts up from 0.
private const val ATTEMPT = "attempt"
private const val CHECK_AFTER_MS = 5_000L
private const val ANNOUNCE_AFTER_MS = 10_000L
private const val OFF_MS = 2_000L
private const val RETRY_AFTER_MS = 30_000L

// Hidden constant of Settings.Global.
internal const val WIRELESS_DEBUGGING = "adb_wifi_enabled"

/** Only a computer can grant this, over adb, so the permission is the on switch. */
fun canRearm(context: Context): Boolean = context.hasPermission(Manifest.permission.WRITE_SECURE_SETTINGS)

fun scheduleRearm(context: Context, attempt: Int = 0) {
    val job = JobInfo.Builder(JOB_ID, ComponentName(context, Rearm::class.java))
        .setRequiredNetworkType(JobInfo.NETWORK_TYPE_UNMETERED)
        .setExtras(PersistableBundle().apply { putInt(ATTEMPT, attempt) })
    if (attempt > 0) job.setMinimumLatency(RETRY_AFTER_MS)
    context.getSystemService(JobScheduler::class.java).schedule(job.build())
}

fun isWirelessDebuggingOn(context: Context): Boolean =
    Settings.Global.getInt(context.contentResolver, WIRELESS_DEBUGGING, 0) == 1

fun isRearmScheduled(context: Context): Boolean =
    context.getSystemService(JobScheduler::class.java).getPendingJob(JOB_ID) != null

/** Turns wireless debugging on after a restart or a Wi-Fi change, and checks that it stayed on. */
class Rearm : JobService() {
    private val handler = Handler(Looper.getMainLooper())

    override fun onStartJob(params: JobParameters): Boolean {
        if (!canRearm(this)) return false
        markTriedConnection(this)
        set(1)
        // Turned on as the network comes up, Android can leave it on without announcing it over
        // mDNS, and no computer finds the phone. Off and on again once settled announces it.
        after(ANNOUNCE_AFTER_MS) {
            if (isOn()) set(0)
            after(OFF_MS) {
                set(1)
                after(CHECK_AFTER_MS) {
                    val next = nextAttempt(canRearm(this), isOn(), params.extras.getInt(ATTEMPT))
                    jobFinished(params, false)
                    // Same id, so this replaces the finished job.
                    next?.let { scheduleRearm(this, it) }
                }
            }
        }
        return true
    }

    private fun set(value: Int) {
        Settings.Global.putInt(contentResolver, WIRELESS_DEBUGGING, value)
    }

    private fun isOn() = isWirelessDebuggingOn(this)

    private fun after(ms: Long, block: () -> Unit) {
        handler.postDelayed(block, ms)
    }

    override fun onStopJob(params: JobParameters): Boolean {
        handler.removeCallbacksAndMessages(null)
        return true
    }
}
