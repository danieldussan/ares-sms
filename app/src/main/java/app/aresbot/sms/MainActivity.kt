package app.aresbot.sms

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.aresbot.sms.ui.AresTheme
import app.aresbot.sms.ui.HomeScreen
import app.aresbot.sms.ui.MessagesScreen

private enum class Tab(@StringRes val label: Int, @DrawableRes val icon: Int) {
    HOME(R.string.tab_home, R.drawable.ic_home),
    MESSAGES(R.string.tab_messages, R.drawable.ic_message),
}

class MainActivity : ComponentActivity() {
    private var tab by mutableStateOf(Tab.HOME)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            open(intent)
        } else {
            tab = Tab.entries[savedInstanceState.getInt(KEY_TAB)]
        }
        setContent {
            AresTheme {
                Scaffold(
                    bottomBar = {
                        NavigationBar {
                            Tab.entries.forEach {
                                NavigationBarItem(
                                    selected = tab == it,
                                    onClick = { tab = it },
                                    icon = { Icon(painterResource(it.icon), contentDescription = null) },
                                    label = { Text(stringResource(it.label)) },
                                )
                            }
                        }
                    },
                ) { padding ->
                    val modifier = Modifier.padding(padding).consumeWindowInsets(padding)
                    when (tab) {
                        Tab.HOME -> HomeScreen(modifier)
                        Tab.MESSAGES -> MessagesScreen(modifier)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        open(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_TAB, tab.ordinal)
    }

    private fun open(intent: Intent) {
        if (intent.getBooleanExtra(EXTRA_OPEN_MESSAGES, false)) tab = Tab.MESSAGES
    }

    companion object {
        const val EXTRA_OPEN_MESSAGES = "open_messages"
        private const val KEY_TAB = "tab"
    }
}
