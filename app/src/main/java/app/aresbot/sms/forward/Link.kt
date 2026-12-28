package app.aresbot.sms.forward

import android.content.Context
import android.content.SharedPreferences
import app.aresbot.sms.BuildConfig

fun api() = Api(BuildConfig.API_BASE, allowHttp = BuildConfig.DEBUG)

private const val TOKEN = "token"
private const val FORWARDING = "forwarding"
private const val REVOKED = "revoked"
private const val NAME = "name"
private const val LAST_UPLOAD = "last_upload"
private const val SENT_STATE = "sent_state"

/** The link with Ares, in private preferences. The token can only upload; never log it. */
class Link(context: Context) {
    val preferences: SharedPreferences = context.getSharedPreferences("link", Context.MODE_PRIVATE)

    val token: String? get() = preferences.getString(TOKEN, null)
    val name: String? get() = preferences.getString(NAME, null)
    val revoked: Boolean get() = preferences.getBoolean(REVOKED, false)
    val lastUploadAt: Long? get() = preferences.getLong(LAST_UPLOAD, 0).takeIf { it > 0 }

    var forwarding: Boolean
        get() = preferences.getBoolean(FORWARDING, true)
        set(value) = preferences.edit().putBoolean(FORWARDING, value).apply()

    /** The last state the server accepted, to notice changes made while the app was closed. */
    var sentState: String?
        get() = preferences.getString(SENT_STATE, null)
        set(value) = preferences.edit().putString(SENT_STATE, value).apply()

    fun linked(token: String, name: String) =
        preferences.edit().clear().putString(TOKEN, token).putString(NAME, name).apply()

    fun uploaded(at: Long) = preferences.edit().putLong(LAST_UPLOAD, at).apply()

    fun unlinked() = preferences.edit().clear().apply()

    /** Ignored when [used] is no longer the token: the phone was linked again meanwhile. */
    fun revoke(used: String) {
        if (token == used) preferences.edit().clear().putBoolean(REVOKED, true).apply()
    }
}
