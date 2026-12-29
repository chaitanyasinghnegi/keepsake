package com.keepsake.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.keepsake.app.ui.theme.CardSurface
import com.keepsake.app.ui.theme.HairlineBorder
import com.keepsake.app.ui.theme.Radius

/**
 * Calm flat tonal card surface inspired by StoryPad × shadcn/ui:
 * - Solid-ish charcoal backing (#131211 at 95% alpha) with zero heavy drop glows.
 * - Crisp flat 1dp hairline border (#F4F3EE at 8% alpha).
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Radius.lg),
    backingColor: Color = CardSurface,
    containerColor: Color = Color.Transparent,
    borderColor: Color? = null,
    borderWidth: Dp = 1.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    @Suppress("UNUSED_PARAMETER") enableBlur: Boolean = false,
    @Suppress("UNUSED_PARAMETER") blurRadiusPx: Float = 0f,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(backingColor)
            .background(containerColor)
            .border(
                width = borderWidth,
                color = borderColor ?: HairlineBorder,
                shape = shape
            )
            .padding(contentPadding),
        content = content
    )
}
