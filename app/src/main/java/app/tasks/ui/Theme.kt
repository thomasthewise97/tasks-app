package app.tasks.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import app.tasks.domain.Priority
import app.tasks.domain.ThemeMode

val Accent = Color(0xFF4772FA)
val HighPriority = Color(0xFFE85D4C)
val MediumPriority = Color(0xFFF5A623)
val LowPriority = Color(0xFF4772FA)
val NonePriority = Color(0xFFC5C7CE)

private val LightColors = lightColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    background = Color(0xFFF7F8FA),
    surface = Color.White,
    onBackground = Color(0xFF1F2329),
    onSurface = Color(0xFF1F2329),
    surfaceVariant = Color(0xFFF0F2F5),
    outline = Color(0xFFE4E6EB),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7B97FF),
    onPrimary = Color(0xFF0E1320),
    background = Color(0xFF121418),
    surface = Color(0xFF1B1E24),
    onBackground = Color(0xFFE8EAED),
    onSurface = Color(0xFFE8EAED),
    surfaceVariant = Color(0xFF252830),
    outline = Color(0xFF343842),
)

fun priorityColor(priority: Priority): Color = when (priority) {
    Priority.HIGH -> HighPriority
    Priority.MEDIUM -> MediumPriority
    Priority.LOW -> LowPriority
    Priority.NONE -> NonePriority
}

@Composable
fun TasksTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, content = content)
}
