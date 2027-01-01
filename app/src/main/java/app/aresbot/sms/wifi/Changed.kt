package app.aresbot.sms.wifi

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.provider.Settings

private const val JOB_ID = 1_000_001 // Next to Rearm's.
private const val RECHECK_JOB_ID = 1_000_002
private const val RECHECK_AFTER_MS = 60_000L
private const val PREFERENCES = "wifi"
private const val TRIED = "tried"

/**
 * Has Android start [Changed] on an unmetered network when the setting changes and, while it is off,
 * again after a while: arriving at another Wi-Fi then changes no setting. A network callback with a
 * PendingIntent is delivered only once, and registering it again on a Wi-Fi fires it right away.
 */
fun watchWirelessDebugging(context: Context) {
    val setting = JobInfo.TriggerContentUri(Settings.Global.getUriFor(WIRELESS_DEBUGGING), 0)
    val job = JobInfo.Builder(JOB_ID, ComponentName(context, Changed::class.java))
        .addTriggerContentUri(setting)
        .setRequiredNetworkType(JobInfo.NETWORK_TYPE_UNMETERED)
        .build()
    val scheduler = context.getSystemService(JobScheduler::class.java)
    scheduler.schedule(job)
    if (rechecks(canRearm(context), isWirelessDebuggingOn(context))) {
        val recheck = JobInfo.Builder(RECHECK_JOB_ID, ComponentName(context, Changed::class.java))
            .setMinimumLatency(RECHECK_AFTER_MS)
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_UNMETERED)
            .build()
        scheduler.schedule(recheck)
    }
}

fun forgetTriedConnection(context: Context) {
    preferences(context).edit().remove(TRIED).apply()
}

/** Keeps [Changed] from adding a try to a connection that is getting them already. */
fun markTriedConnection(context: Context) {
    wifiConnection(context)?.let { preferences(context).edit().putLong(TRIED, it).apply() }
}

private fun preferences(context: Context) = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

// The active network can be a VPN; the setting depends on the Wi-Fi under it.
@Suppress("DEPRECATION")
private fun wifiConnection(context: Context): Long? {
    val manager = context.getSystemService(ConnectivityManager::class.java)
    return manager.allNetworks.firstOrNull { network ->
        manager.getNetworkCapabilities(network)?.run {
            hasTransport(NetworkCapabilities.TRANSPORT_WIFI) && !hasTransport(NetworkCapabilities.TRANSPORT_VPN)
        } == true
    }?.networkHandle
}

/** Android turns wireless debugging off when the Wi-Fi is lost or changes; this brings it back. */
class Changed : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        if (!canRearm(this)) return false
        val wifi = wifiConnection(this)
        val preferences = preferences(this)
        val tried = if (preferences.contains(TRIED)) preferences.getLong(TRIED, 0) else null
        if (triesConnection(true, isWirelessDebuggingOn(this), wifi, tried, isRearmScheduled(this))) {
            preferences.edit().putLong(TRIED, wifi!!).apply()
            scheduleRearm(this, attempt = MAX_RETRIES)
        }
        // Neither a content trigger nor a delay fires twice.
        watchWirelessDebugging(this)
        return false
    }

    override fun onStopJob(params: JobParameters) = false
}
