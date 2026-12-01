package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val AppstolicLightColors = lightColorScheme(
    primary = EmeraldRoyal,
    onPrimary = PureWhite,
    primaryContainer = EmeraldSoftTint,
    onPrimaryContainer = EmeraldDeep,
    secondary = WineRed,
    onSecondary = PureWhite,
    secondaryContainer = WineSoftTint,
    onSecondaryContainer = WineDeep,
    tertiary = GoldLiturgical,
    onTertiary = EmeraldDeep,
    tertiaryContainer = GoldSoftTint,
    onTertiaryContainer = WineDeep,
    background = IvoryBackground,
    onBackground = SlateInk,
    surface = PureWhite,
    onSurface = SlateInk,
    surfaceVariant = IvoryBackground,
    onSurfaceVariant = MutedSlate,
    outline = BorderWarm,
)

private val AppstolicDarkColors = darkColorScheme(
    primary = EmeraldVibrant,
    onPrimary = PureWhite,
    primaryContainer = EmeraldDeep,
    onPrimaryContainer = GoldBright,
    secondary = WineRed,
    onSecondary = PureWhite,
    tertiary = GoldBright,
    onTertiary = EmeraldDeep,
    background = EmeraldDeep,
    onBackground = PureWhite,
    surface = EmeraldDeep,
    onSurface = PureWhite,
)

@Composable
fun AppstolicTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) AppstolicDarkColors else AppstolicLightColors,
        typography = Typography,
        content = content,
    )
}
