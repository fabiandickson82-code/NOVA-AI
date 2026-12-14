package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NovaDarkColorScheme = darkColorScheme(
    primary = NovaElectricCyan,
    onPrimary = NovaDeepSpaceNavy,
    primaryContainer = NovaElevatedNavy,
    onPrimaryContainer = NovaStellarWhite,
    secondary = NovaCosmicViolet,
    onSecondary = NovaStellarWhite,
    secondaryContainer = ColorTokens.VioletContainer,
    onSecondaryContainer = NovaStellarWhite,
    tertiary = NovaAuroraMint,
    onTertiary = NovaDeepSpaceNavy,
    tertiaryContainer = ColorTokens.MintContainer,
    onTertiaryContainer = NovaStellarWhite,
    background = NovaDeepSpaceNavy,
    onBackground = NovaStellarWhite,
    surface = NovaNebulaNavy,
    onSurface = NovaStellarWhite,
    surfaceVariant = NovaElevatedNavy,
    onSurfaceVariant = NovaMutedText,
    outline = NovaOutlineSubtle,
    outlineVariant = NovaOutlineGlow,
    error = NovaCrimsonError,
    onError = NovaDeepSpaceNavy
)

private object ColorTokens {
    val VioletContainer = androidx.compose.ui.graphics.Color(0xFF281F50)
    val MintContainer = androidx.compose.ui.graphics.Color(0xFF103839)
}

private val NovaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun NovaAiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NovaDarkColorScheme,
        typography = NovaTypography,
        shapes = NovaShapes,
        content = content
    )
}
