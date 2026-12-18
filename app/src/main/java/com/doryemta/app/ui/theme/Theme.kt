package com.doryemta.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable


private val LightColors = lightColorScheme(
    primary = RedPrimary,
    onPrimary = androidx.compose.ui.graphics.Color.White,
    primaryContainer = RedContainer,
    onPrimaryContainer = OnRedContainer,
    secondary = RedPrimaryDark,
    background = AppBackground,
    surface = androidx.compose.ui.graphics.Color.White,
    surfaceVariant = GreyContainer,
    error = RedBusy
)

private val DarkColors = darkColorScheme(
    primary = RedLight,
    onPrimary = androidx.compose.ui.graphics.Color.Black,
    primaryContainer = RedPrimaryDark,
    onPrimaryContainer = androidx.compose.ui.graphics.Color.White,
    secondary = RedContainer,
    background = AppBackgroundDark,
    surface = androidx.compose.ui.graphics.Color(0xFF1E1E1E),
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFF2A2A2A)
)

@Composable
fun DoryEmtaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        content = content
    )
}
