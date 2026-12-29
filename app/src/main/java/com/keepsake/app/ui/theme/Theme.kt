package com.keepsake.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

val KeepsakeDarkColorScheme = darkColorScheme(
    primary = Terracotta,
    onPrimary = Bone,
    primaryContainer = PrimaryContainer,
    onPrimaryContainer = OnPrimaryContainer,
    secondary = WarmGray,
    onSecondary = MatteBlack,
    background = MatteBlack,
    onBackground = Bone,
    surface = MatteBlack,
    onSurface = Bone,
    surfaceVariant = SurfaceContainer,
    onSurfaceVariant = WarmGray,
    surfaceContainer = SurfaceContainer,
    surfaceContainerHigh = SurfaceContainerHigh,
    outline = WarmGray,
    outlineVariant = OutlineVariant,
    error = ErrorRed,
    onError = OnErrorWhite
)

val KeepsakeShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

/**
 * Re-anchored app-wide text scale multipliers:
 * - small:  1.00f (current baseline size)
 * - medium: 1.12f (noticeably larger)
 * - large:  1.25f (comfortably large)
 */
fun textScaleToMultiplier(scaleKey: String?): Float = when (scaleKey) {
    "medium" -> 1.12f
    "large" -> 1.25f
    else -> 1.00f
}

@Composable
fun KeepsakeTheme(
    fontScaleMultiplier: Float = 1.00f,
    content: @Composable () -> Unit
) {
    val currentDensity = LocalDensity.current
    val scaledDensity = Density(
        density = currentDensity.density,
        fontScale = currentDensity.fontScale * fontScaleMultiplier
    )

    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        MaterialTheme(
            colorScheme = KeepsakeDarkColorScheme,
            typography = KeepsakeTypography,
            shapes = KeepsakeShapes,
            content = content
        )
    }
}
