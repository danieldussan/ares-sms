package app.aresbot.sms.sms

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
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

/** Only the default SMS app may write here, and as such it must: nobody else stores the SMS. Returns its id. */
fun storeSms(context: Context, sms: Incoming, sentAt: Long, subscriptionId: Int): Long? {
    val values = ContentValues().apply {
        put(Sms.ADDRESS, sms.sender)
        put(Sms.BODY, sms.body)
        put(Sms.DATE, System.currentTimeMillis())
        put(Sms.DATE_SENT, sentAt)
        put(Sms.SUBSCRIPTION_ID, subscriptionId)
        put(Sms.READ, 0)
        put(Sms.SEEN, 0)
    }
    return context.contentResolver.insert(Sms.Inbox.CONTENT_URI, values)?.let(ContentUris::parseId)
}

private val COLUMNS = arrayOf(Sms._ID, Sms.ADDRESS, Sms.BODY, Sms.DATE, Sms.SUBSCRIPTION_ID, Sms.READ)

private fun Cursor.message() = Message(
    id = getLong(0),
    sender = getString(1),
    body = getString(2).orEmpty(),
    receivedAt = getLong(3),
    subscriptionId = if (isNull(4)) UNKNOWN_SUBSCRIPTION else getInt(4),
    read = getInt(5) != 0,
)

fun storedMessage(context: Context, id: Long): Message? = context.contentResolver.query(
    ContentUris.withAppendedId(Sms.CONTENT_URI, id), COLUMNS, null, null, null,
)?.use { if (it.moveToFirst()) it.message() else null }

/** Newest first. Null when the provider cannot be read. */
fun newestMessages(context: Context): List<Message>? {
    val cursor = context.contentResolver.query(
        Sms.Inbox.CONTENT_URI, COLUMNS, null, null, "${Sms.DATE} DESC",
    ) ?: return null
    return cursor.use {
        buildList {
            while (size < LIMIT && it.moveToNext()) add(it.message())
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
