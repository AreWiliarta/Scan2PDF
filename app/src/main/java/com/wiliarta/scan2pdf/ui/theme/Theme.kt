package com.wiliarta.scan2pdf.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

private val LightColorScheme = lightColorScheme(
    primary = RoyalBlue,
    onPrimary = PureWhiteSurface,
    primaryContainer = PrimaryContainerBlue,
    onPrimaryContainer = RoyalBlueDark,
    secondary = SlateSecondaryText,
    onSecondary = PureWhiteSurface,
    background = OffWhiteBackground,
    onBackground = DeepSlateText,
    surface = PureWhiteSurface,
    onSurface = DeepSlateText,
    surfaceVariant = SurfaceContainerGray,
    onSurfaceVariant = SlateSecondaryText,
    outline = StructuralBorder,
    error = CrimsonDanger,
    onError = PureWhiteSurface
)

@Composable
fun Scan2PDFTheme(
    content: @Composable () -> Unit
) {
    val currentDensity = LocalDensity.current
    val clampedDensity = Density(
        density = currentDensity.density,
        fontScale = currentDensity.fontScale.coerceIn(0.95f, 1.05f)
    )

    CompositionLocalProvider(LocalDensity provides clampedDensity) {
        MaterialTheme(
            colorScheme = LightColorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
