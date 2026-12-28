package app.aresbot.sms.ui

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import app.aresbot.sms.R
import app.aresbot.sms.forward.Link
import app.aresbot.sms.forward.LinkReply
import app.aresbot.sms.forward.api
import app.aresbot.sms.forward.linkCode
import app.aresbot.sms.forward.linkCodeInput
import app.aresbot.sms.forward.sendState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val NAME_LIMIT = 64

@Composable
fun LinkSection(link: Link, version: Int) {
    val token = remember(version) { link.token }
    if (token == null) LinkForm(link) else LinkedSection(link, token, version)
}

@Composable
private fun LinkForm(link: Link) {
    val context = LocalContext.current.applicationContext
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    var code by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf(Build.MODEL) }
    var error by rememberSaveable { mutableStateOf<Int?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun submit() {
        if (busy) return
        val valid = linkCode(code)
        if (valid == null) {
            error = R.string.link_short_code
            return
        }
        focus.clearFocus()
        busy = true
        error = null
        val phone = name.trim().ifEmpty { Build.MODEL }
        scope.launch {
            // Saved in the same block, so leaving the screen cannot lose a token already given.
            val reply = withContext(Dispatchers.IO) {
                api().link(valid, phone).also {
                    if (it is LinkReply.Linked) {
                        link.linked(it.token, phone)
                        sendState(context)
                    }
                }
            }
            busy = false
            error = when (reply) {
                is LinkReply.Linked -> null
                LinkReply.BadCode -> R.string.link_bad_code
                LinkReply.Retry -> R.string.link_retry
                LinkReply.Failed -> R.string.link_failed
            }
        }
    }

    Section(stringResource(R.string.link_title)) {
        Text(stringResource(R.string.link_intro))
        OutlinedTextField(
            value = code,
            onValueChange = {
                code = linkCodeInput(it)
                error = null
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy,
            label = { Text(stringResource(R.string.link_code_label)) },
            placeholder = { Text(stringResource(R.string.link_code_hint)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Ascii,
                imeAction = ImeAction.Next,
            ),
        )
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(NAME_LIMIT) },
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy,
            label = { Text(stringResource(R.string.link_name_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
        )
        error?.let {
            Text(
                stringResource(it),
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = MaterialTheme.colorScheme.error,
            )
        }
        Button(onClick = ::submit, enabled = !busy) {
            Text(stringResource(if (busy) R.string.link_busy else R.string.link_button))
        }
    }
}
