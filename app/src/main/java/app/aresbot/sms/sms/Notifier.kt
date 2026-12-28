package app.aresbot.sms.sms

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import app.aresbot.sms.MainActivity
import app.aresbot.sms.R
import java.util.concurrent.atomic.AtomicInteger

private const val CHANNEL = "messages"
private val nextId = AtomicInteger((System.currentTimeMillis() / 1000).toInt())

// Without the permission notify() is a no-op; the SMS is already stored by then.
@SuppressLint("MissingPermission")
fun notifyMessage(context: Context, title: String, text: String, detail: String? = null) {
    val manager = context.getSystemService(NotificationManager::class.java)
    manager.createNotificationChannel(
        NotificationChannel(
            CHANNEL,
            context.getString(R.string.channel_messages),
            NotificationManager.IMPORTANCE_HIGH,
        ),
    )

    val open = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_OPEN_MESSAGES, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    fun builder() = Notification.Builder(context, CHANNEL)
        .setSmallIcon(R.drawable.ic_message)
        .setContentIntent(open)
        .setAutoCancel(true)
        .setCategory(Notification.CATEGORY_MESSAGE)

    manager.notify(
        nextId.incrementAndGet(),
        builder()
            .setContentTitle(title)
            .setContentText(text)
            .setSubText(detail)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setPublicVersion(
                builder().setContentTitle(context.getString(R.string.notification_public)).build(),
            )
            .build(),
    )
}
