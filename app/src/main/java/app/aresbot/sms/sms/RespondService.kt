package app.aresbot.sms.sms

import android.app.Service
import android.content.Intent
import android.os.IBinder

/** Required for the default SMS role. This app never sends, so it does nothing. */
class RespondService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        stopSelf(startId)
        return START_NOT_STICKY
    }
}
