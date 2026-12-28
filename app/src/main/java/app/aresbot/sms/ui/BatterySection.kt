package app.aresbot.sms.ui

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.aresbot.sms.R

/** Shown only while the system restricts the app. */
@SuppressLint("BatteryLife") // Installed by hand, and a late code is a lost code.
@Composable
fun BatterySection(version: Int) {
    val context = LocalContext.current
    val ignoring = remember(version) {
        context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)
    }
    val restricted = remember(version) {
        context.getSystemService(ActivityManager::class.java).isBackgroundRestricted
    }
    if (ignoring && !restricted) return

    val app = Uri.fromParts("package", context.packageName, null)
    Section(stringResource(R.string.battery_title)) {
        Text(stringResource(R.string.battery_body))
        Button(
            onClick = {
                // A restriction set by the person can only be lifted in the app's settings.
                val action = if (restricted) {
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                } else {
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
                }
                context.startActivity(Intent(action, app))
            },
        ) { Text(stringResource(R.string.battery_allow)) }
    }
}
