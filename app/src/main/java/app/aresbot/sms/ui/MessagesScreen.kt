package app.aresbot.sms.ui

import android.Manifest
import android.content.SharedPreferences
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Telephony
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.aresbot.sms.R
import app.aresbot.sms.forward.MAX_AGE_MS
import app.aresbot.sms.forward.Results
import app.aresbot.sms.forward.Status
import app.aresbot.sms.forward.parseCode
import app.aresbot.sms.sms.Message
import app.aresbot.sms.sms.activeSims
import app.aresbot.sms.sms.copySecret
import app.aresbot.sms.sms.hasPermission
import app.aresbot.sms.sms.markAllRead
import app.aresbot.sms.sms.newestMessages
import app.aresbot.sms.sms.simLabel
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class Row(val message: Message, val sim: String, val status: Status?)

private sealed interface Inbox {
    data object Loading : Inbox
    data object NoPermission : Inbox
    data object Failed : Inbox
    data class Loaded(val rows: List<Row>) : Inbox
}

@Composable
fun MessagesScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var inbox by remember { mutableStateOf<Inbox>(Inbox.Loading) }
    var changes by remember { mutableIntStateOf(0) }

    LifecycleResumeEffect(Unit) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                changes++
            }
        }
        val results = Results(context).preferences
        // Kept in a variable: preferences hold their listeners weakly.
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> changes++ }
        results.registerOnSharedPreferenceChangeListener(listener)
        if (context.hasPermission(Manifest.permission.READ_SMS)) {
            context.contentResolver.registerContentObserver(Telephony.Sms.CONTENT_URI, true, observer)
        }
        changes++
        onPauseOrDispose {
            results.unregisterOnSharedPreferenceChangeListener(listener)
            context.contentResolver.unregisterContentObserver(observer)
        }
    }

    LaunchedEffect(changes) {
        if (changes == 0) return@LaunchedEffect
        inbox = withContext(Dispatchers.IO) {
            if (!context.hasPermission(Manifest.permission.READ_SMS)) return@withContext Inbox.NoPermission
            try {
                val messages = newestMessages(context) ?: return@withContext Inbox.Failed
                // Ignored by Android unless this is the default SMS app.
                if (messages.any { !it.read }) markAllRead(context)
                val sims = activeSims(context)
                val results = Results(context)
                Inbox.Loaded(messages.map { Row(it, simLabel(context, sims, it.subscriptionId), results[it.id]) })
            } catch (_: Exception) {
                Inbox.Failed
            }
        }
    }

    Box(modifier.fillMaxSize()) {
        when (val state = inbox) {
            Inbox.Loading -> {
                val loading = stringResource(R.string.messages_loading)
                CircularProgressIndicator(Modifier.align(Alignment.Center).semantics { contentDescription = loading })
            }
            Inbox.NoPermission -> Notice(stringResource(R.string.messages_no_permission))
            Inbox.Failed -> Notice(stringResource(R.string.messages_error))
            is Inbox.Loaded -> if (state.rows.isEmpty()) {
                Notice(
                    stringResource(R.string.messages_empty_body),
                    title = stringResource(R.string.messages_empty_title),
                )
            } else {
                MessageList(state.rows)
            }
        }
    }
}

@Composable
private fun Notice(body: String, title: String? = null) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        title?.let { Text(it, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center) }
        Text(body, textAlign = TextAlign.Center)
    }
}

@Composable
private fun MessageList(rows: List<Row>) {
    val time = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
    val list = rememberLazyListState()
    // A list with keys stays on the message being read, so a new one would arrive out of sight above it.
    LaunchedEffect(rows.first().message.id) { list.animateScrollToItem(0) }
    LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(vertical = 8.dp)) {
        items(rows, key = { it.message.id }) { (message, sim, status) ->
            Column(
                Modifier.fillMaxWidth()
                    .animateItem()
                    .semantics(mergeDescendants = true) {}
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    message.sender ?: stringResource(R.string.sender_unknown),
                    style = MaterialTheme.typography.titleMedium,
                )
                SelectionContainer { Text(message.body, style = MaterialTheme.typography.bodyLarge) }
                Text(
                    "$sim · ${time.format(Date(message.receivedAt))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                status?.let { ForwardStatus(it, message.receivedAt) }
                remember(message.body) { parseCode(message.body) }?.let { CopyCode(it) }
            }
            HorizontalDivider()
        }
    }
}

@Composable
private fun CopyCode(code: String) {
    val context = LocalContext.current
    var copied by remember(code) { mutableStateOf(false) }
    OutlinedButton(onClick = {
        copySecret(context, code)
        copied = true
    }) {
        Text(stringResource(if (copied) R.string.code_copied else R.string.code_copy))
    }
}

@Composable
private fun ForwardStatus(status: Status, receivedAt: Long) {
    // Without network the upload cannot even run to say that it is too late.
    val late = status == Status.PENDING && System.currentTimeMillis() - receivedAt >= MAX_AGE_MS
    val shown = if (late) Status.EXPIRED else status
    Text(
        stringResource(
            when (shown) {
                Status.PENDING -> R.string.status_pending
                Status.SENT -> R.string.status_sent
                Status.FAILED -> R.string.status_failed
                Status.OFF -> R.string.status_off
                Status.NO_NUMBER -> R.string.status_no_number
                Status.UNKNOWN_SIM -> R.string.status_unknown_sim
                Status.EXPIRED -> R.string.status_expired
            },
        ),
        style = MaterialTheme.typography.labelLarge,
        color = when (shown) {
            Status.SENT -> MaterialTheme.colorScheme.primary
            Status.PENDING, Status.OFF -> MaterialTheme.colorScheme.onSurfaceVariant
            else -> MaterialTheme.colorScheme.error
        },
    )
}
