package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = TangerinePrimary,
    onPrimary = TangerineOnPrimary,
    primaryContainer = TangerineContainer,
    onPrimaryContainer = TangerineOnContainer,
    secondary = MintSensor,
    onSecondary = MintOnSensor,
    secondaryContainer = MintContainer,
    onSecondaryContainer = MintOnContainer,
    tertiary = HoneyTertiary,
    onTertiary = TangerineOnPrimary,
    tertiaryContainer = HoneyContainer,
    onTertiaryContainer = HoneyOnContainer,
    background = EspressoCanvas,
    onBackground = SlateTextPrimary,
    surface = SlateSurface,
    onSurface = SlateTextPrimary,
    surfaceVariant = SlateSurfaceHigh,
    onSurfaceVariant = SlateTextSecondary,
    outline = SlateOutline,
    outlineVariant = SlateOutline,
    error = CoralError,
    errorContainer = CoralErrorContainer
)

private val LightColorScheme = lightColorScheme(
    primary = TangerineLightPrimary,
    onPrimary = CreamSurface,
    primaryContainer = TangerineOnContainer,
    onPrimaryContainer = TangerineContainer,
    secondary = MintLightSecondary,
    onSecondary = CreamSurface,
    secondaryContainer = MintOnContainer,
    onSecondaryContainer = MintContainer,
    tertiary = HoneyTertiary,
    onTertiary = CreamTextPrimary,
    background = CreamCanvas,
    onBackground = CreamTextPrimary,
    surface = CreamSurface,
    onSurface = CreamTextPrimary,
    surfaceVariant = CreamSurfaceHigh,
    onSurfaceVariant = CreamTextSecondary,
    outline = CreamOutline,
    outlineVariant = CreamOutline,
    error = CoralError,
    errorContainer = CoralErrorContainer
)

private val GeserAjaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun GeserAjaTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = GeserAjaTypography,
        shapes = GeserAjaShapes,
        content = content
    )
}
