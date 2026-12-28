package io.github.fellenex.nfclock.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Blue, like the final screens of 2015. */
private val lightColors = lightColorScheme(
    primary = Color(0xFF0269A4),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF0269A4),
    onPrimaryContainer = Color.White,
)
private val darkColors = darkColorScheme(
    primary = Color(0xFF8ECAFF),
    onPrimary = Color(0xFF003351),
    primaryContainer = Color(0xFF004B74),
    onPrimaryContainer = Color(0xFFCDE5FF),
)

@Composable
fun NFClockTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) darkColors else lightColors,
        content = content,
    )
}
