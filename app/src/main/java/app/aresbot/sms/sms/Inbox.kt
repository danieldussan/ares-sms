package app.aresbot.sms.sms

import android.content.ContentValues
import android.content.Context
import android.provider.Telephony.Sms

data class Message(
    val id: Long,
    val sender: String?,
    val body: String,
    val receivedAt: Long,
    val subscriptionId: Int,
    val read: Boolean,
)

private const val LIMIT = 200

/** Only the default SMS app may write here, and as such it must: nobody else stores the SMS. */
fun storeSms(context: Context, sms: Incoming, sentAt: Long, subscriptionId: Int): Boolean {
    val values = ContentValues().apply {
        put(Sms.ADDRESS, sms.sender)
        put(Sms.BODY, sms.body)
        put(Sms.DATE, System.currentTimeMillis())
        put(Sms.DATE_SENT, sentAt)
        put(Sms.SUBSCRIPTION_ID, subscriptionId)
        put(Sms.READ, 0)
        put(Sms.SEEN, 0)
    }
    return context.contentResolver.insert(Sms.Inbox.CONTENT_URI, values) != null
}

/** Newest first. Null when the provider cannot be read. */
fun newestMessages(context: Context): List<Message>? {
    val columns = arrayOf(Sms._ID, Sms.ADDRESS, Sms.BODY, Sms.DATE, Sms.SUBSCRIPTION_ID, Sms.READ)
    val cursor = context.contentResolver.query(
        Sms.Inbox.CONTENT_URI, columns, null, null, "${Sms.DATE} DESC",
    ) ?: return null
    return cursor.use {
        buildList {
            while (size < LIMIT && it.moveToNext()) {
                add(
                    Message(
                        id = it.getLong(0),
                        sender = it.getString(1),
                        body = it.getString(2).orEmpty(),
                        receivedAt = it.getLong(3),
                        subscriptionId = if (it.isNull(4)) UNKNOWN_SUBSCRIPTION else it.getInt(4),
                        read = it.getInt(5) != 0,
                    ),
                )
            }
        }
    }
}

fun markAllRead(context: Context) {
    val values = ContentValues().apply {
        put(Sms.READ, 1)
        put(Sms.SEEN, 1)
    }
    context.contentResolver.update(Sms.Inbox.CONTENT_URI, values, "${Sms.READ} = 0", null)
}
