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
private const val PREFERENCES = "wifi"
private const val TRIED = "tried"

/** Has Android start [Changed] when the setting changes and there is an unmetered network. */
fun watchWirelessDebugging(context: Context) {
    val setting = JobInfo.TriggerContentUri(Settings.Global.getUriFor(WIRELESS_DEBUGGING), 0)
    val job = JobInfo.Builder(JOB_ID, ComponentName(context, Changed::class.java))
        .addTriggerContentUri(setting)
        .setRequiredNetworkType(JobInfo.NETWORK_TYPE_UNMETERED)
        .build()
    context.getSystemService(JobScheduler::class.java).schedule(job)
}

fun forgetTriedConnection(context: Context) {
    preferences(context).edit().remove(TRIED).apply()
}

private fun preferences(context: Context) = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

/** Android turns wireless debugging off when the Wi-Fi is lost or changes; this brings it back. */
class Changed : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        if (!canRearm(this)) return false
        val wifi = wifiConnection()
        val preferences = preferences(this)
        val tried = if (preferences.contains(TRIED)) preferences.getLong(TRIED, 0) else null
        if (triesConnection(true, isWirelessDebuggingOn(this), wifi, tried, isRearmScheduled(this))) {
            preferences.edit().putLong(TRIED, wifi!!).apply()
            scheduleRearm(this, attempt = MAX_RETRIES)
        }
        // A content trigger fires only once.
        watchWirelessDebugging(this)
        return false
    }

    // The active network can be a VPN; the setting depends on the Wi-Fi under it.
    @Suppress("DEPRECATION")
    private fun wifiConnection(): Long? {
        val manager = getSystemService(ConnectivityManager::class.java)
        return manager.allNetworks.firstOrNull { network ->
            manager.getNetworkCapabilities(network)?.run {
                hasTransport(NetworkCapabilities.TRANSPORT_WIFI) && !hasTransport(NetworkCapabilities.TRANSPORT_VPN)
            } == true
        }?.networkHandle
    }

    override fun onStopJob(params: JobParameters) = false
}
