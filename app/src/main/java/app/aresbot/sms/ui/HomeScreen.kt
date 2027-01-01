package app.aresbot.sms.ui

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.aresbot.sms.R
import app.aresbot.sms.forward.Link
import app.aresbot.sms.forward.sendStateIfChanged
import app.aresbot.sms.sms.activeSims
import app.aresbot.sms.sms.hasPermission
import app.aresbot.sms.sms.savedNumber

private val PERMISSIONS = buildList {
    add(Manifest.permission.RECEIVE_SMS to R.string.permission_receive_sms)
    add(Manifest.permission.READ_SMS to R.string.permission_read_sms)
    add(Manifest.permission.SEND_SMS to R.string.permission_send_sms)
    add(Manifest.permission.RECEIVE_MMS to R.string.permission_receive_mms)
    add(Manifest.permission.RECEIVE_WAP_PUSH to R.string.permission_receive_wap)
    add(Manifest.permission.READ_PHONE_STATE to R.string.permission_phone)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        add(Manifest.permission.POST_NOTIFICATIONS to R.string.permission_notifications)
    }
}

private fun Context.openAppSettings() = startActivity(
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.fromParts("package", packageName, null)),
)

@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val roles = remember { context.getSystemService(RoleManager::class.java) }

    // Role, permissions and SIMs change outside the app, so they are re-read on every return.
    var version by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        version++
        onPauseOrDispose {}
    }
    val isDefault = remember(version) { roles.isRoleHeld(RoleManager.ROLE_SMS) }
    val missing = remember(version) { PERMISSIONS.filterNot { context.hasPermission(it.first) } }
    val sims = remember(version) { activeSims(context) }
    val canSeeSims = remember(version) { context.hasPermission(Manifest.permission.READ_PHONE_STATE) }

    // The link, the network and the last upload change while the screen is visible.
    val link = remember { Link(context) }
    LifecycleResumeEffect(Unit) {
        val stop = watchHome(context, link) { version++ }
        onPauseOrDispose { stop() }
    }
    val linked = remember(version) { link.token != null }
    val online = remember(version) { isOnline(context) }
    LaunchedEffect(version) { sendStateIfChanged(context) }

    val askRole = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { version++ }
    val askPermissions =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { version++ }

    Column(
        modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            stringResource(R.string.app_name),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )

        // Problems go first, each with its fix.
        if (!isDefault) {
            Problem(stringResource(R.string.default_title), stringResource(R.string.default_no)) {
                Button(onClick = { askRole.launch(roles.createRequestRoleIntent(RoleManager.ROLE_SMS)) }) {
                    Text(stringResource(R.string.default_ask))
                }
            }
        }
        if (linked && sims.any { savedNumber(context, it.subscriptionId) == null }) {
            Problem(stringResource(R.string.problem_number_title), stringResource(R.string.problem_number_body))
        }
        if (remember(version) { link.revoked }) {
            Problem(stringResource(R.string.problem_revoked_title), stringResource(R.string.problem_revoked_body))
        }
        if (!online) {
            Problem(stringResource(R.string.problem_network_title), stringResource(R.string.problem_network_body)) {
                Button(onClick = { context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS)) }) {
                    Text(stringResource(R.string.problem_network_fix))
                }
            }
        }

        LinkSection(link, version)
        if (linked) BatterySection(version)
        WifiSection(version)

        Section(stringResource(R.string.default_title)) {
            if (isDefault) Text(stringResource(R.string.default_yes))
            // Way back to the previous app, and the way in when Android stops showing the dialog.
            TextButton(onClick = { context.startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)) }) {
                Text(stringResource(R.string.default_open_settings))
            }
        }

        if (missing.isNotEmpty()) {
            Section(stringResource(R.string.permissions_title)) {
                missing.forEach { (_, label) -> Text("• " + stringResource(label)) }
                Button(onClick = { askPermissions.launch(missing.map { it.first }.toTypedArray()) }) {
                    Text(stringResource(R.string.permissions_grant))
                }
                TextButton(onClick = { context.openAppSettings() }) {
                    Text(stringResource(R.string.permissions_open_settings))
                }
            }
        }

        if (Build.MANUFACTURER.equals("Xiaomi", ignoreCase = true)) {
            Section(stringResource(R.string.miui_title)) {
                Text(stringResource(R.string.miui_body))
                TextButton(onClick = { context.openAppSettings() }) {
                    Text(stringResource(R.string.permissions_open_settings))
                }
            }
        }

        Text(
            stringResource(R.string.sims_title),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
        )
        when {
            !canSeeSims -> Text(stringResource(R.string.sims_no_permission))
            sims.isEmpty() -> Text(stringResource(R.string.sims_empty))
            else -> sims.forEach { sim ->
                key(sim.subscriptionId) { SimSection(sim, sims.filter { it != sim }) { version++ } }
            }
        }
    }
}
