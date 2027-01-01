package app.aresbot.sms.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.aresbot.sms.R
import app.aresbot.sms.wifi.canRearm

/** Read only: Ares Connect turns it on and off from the computer. */
@Composable
fun WifiSection(version: Int) {
    val context = LocalContext.current
    val ready = remember(version) { canRearm(context) }

    Section(stringResource(R.string.wifi_title)) {
        Text(stringResource(if (ready) R.string.wifi_ready else R.string.wifi_not_ready))
        Text(stringResource(R.string.wifi_how), style = MaterialTheme.typography.bodySmall)
    }
}
