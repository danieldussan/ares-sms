package app.aresbot.sms.sms

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.aresbot.sms.ui.AresTheme
import app.aresbot.sms.ui.CannotSendScreen

/** Required for the default SMS role: what other apps open to write an SMS. */
class ComposeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { AresTheme { CannotSendScreen(onClose = ::finish) } }
    }
}
