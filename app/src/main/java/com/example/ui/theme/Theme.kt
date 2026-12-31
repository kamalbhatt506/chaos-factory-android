package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ChaosLightColorScheme = lightColorScheme(
    primary = ChaosOrange,
    onPrimary = ChaosWhite,
    primaryContainer = ChaosYellow,
    onPrimaryContainer = ChaosInk,
    secondary = ChaosTeal,
    onSecondary = ChaosInk,
    secondaryContainer = ColorTokens.TealTint,
    onSecondaryContainer = ChaosInk,
    tertiary = ChaosBerry,
    onTertiary = ChaosWhite,
    tertiaryContainer = ColorTokens.BerryTint,
    onTertiaryContainer = ChaosInk,
    background = ChaosCream,
    onBackground = ChaosInk,
    surface = ChaosCreamCard,
    onSurface = ChaosInk,
    surfaceVariant = ColorTokens.CreamVariant,
    onSurfaceVariant = ChaosSlate,
    error = ChaosDanger,
    onError = ChaosWhite,
    outline = ChaosInk,
    outlineVariant = ColorTokens.OutlineSoft,
)

private object ColorTokens {
    val TealTint = androidx.compose.ui.graphics.Color(0xFFC8F7FA)
    val BerryTint = androidx.compose.ui.graphics.Color(0xFFFFD6E5)
    val CreamVariant = androidx.compose.ui.graphics.Color(0xFFF3EBDC)
    val OutlineSoft = androidx.compose.ui.graphics.Color(0x331A2238)
}

private val ChaosShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = ChaosLightColorScheme,
        typography = AppTypography,
        shapes = ChaosShapes,
        content = content
    )
}
