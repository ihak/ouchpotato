package com.hassan.livetv.ui.theme

import androidx.compose.runtime.Composable
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun LiveTVTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = PrimaryBlue,
            onPrimary = OnPrimary,
            surface = SurfaceDark,
            onSurface = OnSurface,
            background = BackgroundDark,
            onBackground = OnBackground,
            secondary = AccentGold,
            onSecondary = OnSecondary,
            error = ErrorRed,
        ),
        content = content
    )
}
