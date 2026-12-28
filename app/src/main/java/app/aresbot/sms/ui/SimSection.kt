package app.aresbot.sms.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import app.aresbot.sms.sms.Sim
import app.aresbot.sms.sms.normalizeNumber
import app.aresbot.sms.sms.saveNumber
import app.aresbot.sms.sms.savedNumber

private enum class Result { NONE, SAVED, INVALID }

@Composable
fun SimSection(sim: Sim) {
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
        saveNumber(context, sim.subscriptionId, normalized)
        input = normalized.orEmpty()
        result = Result.SAVED
        focus.clearFocus()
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
            isError = result == Result.INVALID,
            supportingText = if (result == Result.INVALID) {
                { Text(stringResource(R.string.sim_number_error)) }
            } else {
                null
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { save() }),
        )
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
