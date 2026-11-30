package com.taskflow.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = Color(0xFF6EE7B7),
    onPrimary = Color(0xFF00391F),
    primaryContainer = Color(0xFF14412E),
    onPrimaryContainer = Color(0xFFB7F5D6),
    background = Color(0xFF0B0F14),
    onBackground = Color(0xFFE3E8E6),
    surface = Color(0xFF0B0F14),
    onSurface = Color(0xFFE3E8E6),
    surfaceVariant = Color(0xFF1A2228),
    onSurfaceVariant = Color(0xFFC4CCC8),
    errorContainer = Color(0xFF5C2323),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF1A5FB4),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD3E3FD),
    onPrimaryContainer = Color(0xFF062E6F),
    background = Color(0xFFFAFAFC),
    surface = Color(0xFFFAFAFC),
    surfaceVariant = Color(0xFFEBEEF3),
    onSurfaceVariant = Color(0xFF43474E),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF5C1111)
)

/** Follows the phone's dark / light setting. [forceDark] is used over picture backgrounds. */
@Composable
fun TaskFlowTheme(forceDark: Boolean = false, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (forceDark || isSystemInDarkTheme()) DarkColors else LightColors,
        content = content
    )
}
