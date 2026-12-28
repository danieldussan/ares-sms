package app.aresbot.sms.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import app.aresbot.sms.R
import app.aresbot.sms.forward.forwardIfCode
import kotlin.concurrent.thread

class SmsDeliverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_DELIVER_ACTION) return
        val pending = goAsync()
        thread {
            try {
                receive(context.applicationContext, intent)
            } finally {
                pending.finish()
            }
        }
    }

    private fun receive(context: Context, intent: Intent) {
        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent)?.filterNotNull().orEmpty()
        if (parts.isEmpty()) return
        val sms = join(parts.map { Part(it.displayOriginatingAddress, it.displayMessageBody) })

        // Telephony differs between makers; no SIM lookup may keep the SMS from being stored.
        val sims = runCatching { activeSims(context) }.getOrDefault(emptyList())
        @Suppress("DEPRECATION") // The type of a maker's extra is unknown.
        val subscriptionId = runCatching {
            subscriptionIdOf(
                { key -> intent.extras?.get(key) },
                sims.associate { it.slot to it.subscriptionId },
            )
        }.getOrDefault(UNKNOWN_SUBSCRIPTION)

        val id = try {
            storeSms(context, sms, parts.first().timestampMillis, subscriptionId)
        } catch (e: Exception) {
            Log.e("AresSms", "Could not store an SMS: ${e.javaClass.simpleName}")
            null
        }

        // Only a stored SMS can be forwarded: the upload reads it back by its id.
        if (id != null) {
            runCatching { forwardIfCode(context, id, sms.body, subscriptionId) }
                .onFailure { Log.e("AresSms", "Could not forward an SMS: ${it.javaClass.simpleName}") }
        }

        val text = if (id != null) sms.body else "${context.getString(R.string.notification_not_saved)}\n${sms.body}"
        notifyMessage(
            context,
            title = sms.sender ?: context.getString(R.string.sender_unknown),
            text = text,
            detail = simLabel(context, sims, subscriptionId),
        )
    }
}
