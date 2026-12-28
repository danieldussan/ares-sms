package app.aresbot.sms.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.aresbot.sms.R
import app.aresbot.sms.forward.Link
import app.aresbot.sms.forward.Reply
import app.aresbot.sms.forward.api
import app.aresbot.sms.forward.sendState
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun LinkedSection(link: Link, token: String, version: Int) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val forwarding = remember(version) { link.forwarding }
    val lastUpload = remember(version) { link.lastUploadAt }
    var confirming by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    fun unlink() {
        confirming = false
        busy = true
        failed = false
        scope.launch {
            failed = withContext(Dispatchers.IO) {
                // A token the server no longer knows is already unlinked.
                val gone = api().unlink(token).let { it == Reply.OK || it == Reply.UNAUTHORIZED }
                if (gone) link.unlinked()
                !gone
            }
            busy = false
        }
    }

    Section(stringResource(R.string.linked_title)) {
        link.name?.let { Text(stringResource(R.string.linked_name, it)) }
        Row(
            Modifier.fillMaxWidth()
                .heightIn(min = 48.dp)
                .toggleable(value = forwarding, role = Role.Switch) {
                    link.forwarding = it
                    sendState(context)
                },
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.forwarding_label), Modifier.weight(1f))
            Switch(checked = forwarding, onCheckedChange = null)
        }
        Text(
            lastUpload?.let {
                val time = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                stringResource(R.string.last_upload, time.format(Date(it)))
            } ?: stringResource(R.string.last_upload_never),
            style = MaterialTheme.typography.bodySmall,
        )
        if (failed) {
            Text(
                stringResource(R.string.unlink_failed),
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = MaterialTheme.colorScheme.error,
            )
        }
        TextButton(onClick = { confirming = true }, enabled = !busy) {
            Text(stringResource(if (busy) R.string.unlink_busy else R.string.unlink))
        }
    }

    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text(stringResource(R.string.unlink_title)) },
            text = { Text(stringResource(R.string.unlink_body)) },
            confirmButton = { TextButton(onClick = ::unlink) { Text(stringResource(R.string.unlink)) } },
            dismissButton = {
                TextButton(onClick = { confirming = false }) { Text(stringResource(R.string.unlink_cancel)) }
            },
        )
    }
}
