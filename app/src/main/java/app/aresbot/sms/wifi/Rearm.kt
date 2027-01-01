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
private const val RETRY_AFTER_MS = 30_000L

// Hidden constant of Settings.Global.
private const val WIRELESS_DEBUGGING = "adb_wifi_enabled"

/** Only a computer can grant this, over adb, so the permission is the on switch. */
fun canRearm(context: Context): Boolean = context.hasPermission(Manifest.permission.WRITE_SECURE_SETTINGS)

fun scheduleRearm(context: Context, attempt: Int = 0) {
    val job = JobInfo.Builder(JOB_ID, ComponentName(context, Rearm::class.java))
        .setRequiredNetworkType(JobInfo.NETWORK_TYPE_UNMETERED)
        .setExtras(PersistableBundle().apply { putInt(ATTEMPT, attempt) })
    if (attempt > 0) job.setMinimumLatency(RETRY_AFTER_MS)
    context.getSystemService(JobScheduler::class.java).schedule(job.build())
}

/** Turns wireless debugging on after a restart, and checks that it stayed on. */
class Rearm : JobService() {
    private val handler = Handler(Looper.getMainLooper())

    override fun onStartJob(params: JobParameters): Boolean {
        if (!canRearm(this)) return false
        Settings.Global.putInt(contentResolver, WIRELESS_DEBUGGING, 1)
        handler.postDelayed({
            val stillOn = Settings.Global.getInt(contentResolver, WIRELESS_DEBUGGING, 0) == 1
            val next = nextAttempt(canRearm(this), stillOn, params.extras.getInt(ATTEMPT))
            jobFinished(params, false)
            // Same id, so this replaces the finished job.
            next?.let { scheduleRearm(this, it) }
        }, CHECK_AFTER_MS)
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        handler.removeCallbacksAndMessages(null)
        return true
    }
}
