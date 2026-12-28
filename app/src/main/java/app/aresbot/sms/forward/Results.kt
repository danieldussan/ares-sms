package app.aresbot.sms.forward

import android.content.Context
import android.content.SharedPreferences

private const val KEPT = 200

class Results(context: Context) {
    val preferences: SharedPreferences = context.getSharedPreferences("results", Context.MODE_PRIVATE)

    operator fun get(smsId: Long): Status? =
        preferences.getString(smsId.toString(), null)?.let { name -> Status.entries.find { it.name == name } }

    operator fun set(smsId: Long, status: Status) {
        val editor = preferences.edit().putString(smsId.toString(), status.name)
        val ids = preferences.all.keys.mapNotNull(String::toLongOrNull)
        oldestIds((ids + smsId).distinct(), KEPT).forEach { editor.remove(it.toString()) }
        editor.apply()
    }
}
