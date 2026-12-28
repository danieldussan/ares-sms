package app.aresbot.sms.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.aresbot.sms.R
import app.aresbot.sms.forward.sendState
import app.aresbot.sms.sms.Sim
import app.aresbot.sms.sms.canDetectNumber
import app.aresbot.sms.sms.detectNumber
import app.aresbot.sms.sms.hasPermission
import app.aresbot.sms.sms.normalizeNumber
import app.aresbot.sms.sms.saveNumber
import app.aresbot.sms.sms.savedNumber
import kotlinx.coroutines.delay

private enum class Result { NONE, SAVED, INVALID, DETECTING, DETECTED, FAILED, DENIED, REPEATED, TAKEN }

@Composable
fun SimSection(sim: Sim, others: List<Sim>, onSaved: () -> Unit) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val number = sim.slot + 1
    var input by rememberSaveable { mutableStateOf(savedNumber(context, sim.subscriptionId).orEmpty()) }
    var result by rememberSaveable { mutableStateOf(Result.NONE) }

    fun save() {
        val normalized = normalizeNumber(input)
        if (normalized == null && input.isNotBlank()) {
            result = Result.INVALID
            return
        }
        // Ares tells the SIMs apart by number.
        if (normalized != null && others.any { savedNumber(context, it.subscriptionId) == normalized }) {
            result = Result.TAKEN
            return
        }
        saveNumber(context, sim.subscriptionId, normalized)
        sendState(context)
        onSaved()
        input = normalized.orEmpty()
        result = Result.SAVED
        focus.clearFocus()
    }

    fun detect() {
        result = Result.DETECTING
        detectNumber(context, sim.subscriptionId) { found ->
            if (result != Result.DETECTING) return@detectNumber
            result = when {
                found == null -> Result.FAILED
                // A maker that ignores the chosen SIM answers with the other one's number.
                others.any { savedNumber(context, it.subscriptionId) == found } -> Result.REPEATED
                else -> Result.DETECTED
            }
            if (result == Result.DETECTED) input = found.orEmpty()
        }
    }

    val askCall = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) detect() else result = Result.DENIED
    }

    // Some networks never answer, and a restored screen has no request in flight.
    LaunchedEffect(result) {
        if (result == Result.DETECTING) {
            delay(30_000)
            result = Result.FAILED
        }
    }

    Section(
        listOf(stringResource(R.string.sim_name, number), sim.operator)
            .filter { it.isNotBlank() }
            .joinToString(" · "),
    ) {
        OutlinedTextField(
            value = input,
            onValueChange = {
                input = it
                result = Result.NONE
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.sim_number_label, number)) },
            placeholder = { Text(stringResource(R.string.sim_number_hint)) },
            isError = result == Result.INVALID || result == Result.TAKEN,
            supportingText = when (result) {
                Result.INVALID -> R.string.sim_number_error
                Result.TAKEN -> R.string.sim_number_taken
                else -> null
            }?.let { error -> { Text(stringResource(error)) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { save() }),
        )
        if (sim.canDetectNumber) {
            val detectLabel = stringResource(R.string.sim_number_detect_for, number)
            OutlinedButton(
                onClick = {
                    if (context.hasPermission(Manifest.permission.CALL_PHONE)) detect()
                    else askCall.launch(Manifest.permission.CALL_PHONE)
                },
                modifier = Modifier.semantics { contentDescription = detectLabel },
                enabled = result != Result.DETECTING,
            ) {
                Text(stringResource(R.string.sim_number_detect))
            }
        }
        when (result) {
            Result.DETECTING -> R.string.sim_number_detecting
            Result.DETECTED -> R.string.sim_number_detected
            Result.FAILED -> R.string.sim_number_detect_failed
            Result.DENIED -> R.string.sim_number_detect_denied
            Result.REPEATED -> R.string.sim_number_detect_repeated
            else -> null
        }?.let { Text(stringResource(it), Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
        val saveLabel = stringResource(R.string.sim_number_save_for, number)
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(onClick = ::save, Modifier.semantics { contentDescription = saveLabel }) {
                Text(stringResource(R.string.sim_number_save))
            }
            if (result == Result.SAVED) {
                Text(
                    stringResource(R.string.sim_number_saved),
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
