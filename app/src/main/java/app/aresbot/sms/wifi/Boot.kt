package app.aresbot.sms.wifi

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class Boot : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (schedulesOnBroadcast(intent.action, canRearm(context))) scheduleRearm(context)
    }
}
