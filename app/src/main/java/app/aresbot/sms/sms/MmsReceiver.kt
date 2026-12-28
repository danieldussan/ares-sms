package app.aresbot.sms.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import app.aresbot.sms.R

class MmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.WAP_PUSH_DELIVER_ACTION) return
        notifyMessage(
            context,
            title = context.getString(R.string.app_name),
            text = context.getString(R.string.notification_mms),
        )
    }
}
