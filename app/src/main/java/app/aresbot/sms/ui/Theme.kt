package app.aresbot.sms.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFF0B6B5E),
    onPrimary = Color.White,
    secondary = Color(0xFF3F635C),
    onSurfaceVariant = Color(0xFF3F4946),
    outlineVariant = Color(0xFFBEC9C5),
    secondaryContainer = Color(0xFFCDE8E1),
    onSecondaryContainer = Color(0xFF06201B),
    background = Color(0xFFF7FAF9),
    surface = Color(0xFFF7FAF9),
    surfaceContainer = Color(0xFFEBF1EF),
    surfaceContainerHighest = Color(0xFFDFE7E4),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF7FD6C4),
    onPrimary = Color(0xFF00382F),
    secondary = Color(0xFFB1CCC5),
    onSurfaceVariant = Color(0xFFBEC9C5),
    outlineVariant = Color(0xFF3F4946),
    secondaryContainer = Color(0xFF1F4A42),
    onSecondaryContainer = Color(0xFFCDE8E1),
    background = Color(0xFF0F1514),
    surface = Color(0xFF0F1514),
    surfaceContainer = Color(0xFF1A2220),
    surfaceContainerHighest = Color(0xFF2E3835),
)

@Composable
fun AresTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
