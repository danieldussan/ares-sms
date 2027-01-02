package app.aresbot.sms.wifi

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class Boot : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val granted = canRearm(context)
        if (schedulesOnBroadcast(intent.action, granted)) {
            // Network handles start over with the system, so a saved one could match a new connection.
            forgetTriedConnection(context)
            scheduleRearm(context)
        }
        if (watchesOnBroadcast(intent.action, granted)) watchWirelessDebugging(context)
    }
}
