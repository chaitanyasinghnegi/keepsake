package com.keepsake.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.keepsake.app.ui.theme.Bone
import com.keepsake.app.ui.theme.GlassBackingDark
import com.keepsake.app.ui.theme.GlassRimBottomRight
import com.keepsake.app.ui.theme.GlassRimMid
import com.keepsake.app.ui.theme.GlassRimTopLeft
import com.keepsake.app.ui.theme.Terracotta
import com.keepsake.app.ui.theme.WarmGray

/**
 * Tactile frosted-glass two-option segmented toggle pill with specular rim
 * and damped spring active selection.
 */
@Composable
fun SegmentedPill(
    firstLabel: String,
    secondLabel: String,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val pillShape = RoundedCornerShape(9999.dp)
    val rimBrush = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to GlassRimTopLeft,
            0.55f to GlassRimMid,
            1.0f to GlassRimBottomRight
        )
    )

    Row(
        modifier = modifier
            .clip(pillShape)
            .background(GlassBackingDark)
            .border(width = 0.75.dp, brush = rimBrush, shape = pillShape)
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SegmentItem(
            label = firstLabel,
            selected = selectedIndex == 0,
            onClick = { onSelect(0) }
        )
        SegmentItem(
            label = secondLabel,
            selected = selectedIndex == 1,
            onClick = { onSelect(1) }
        )
    }
}

@Composable
private fun SegmentItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) Terracotta else Color.Transparent,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "segment_bg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) Bone else WarmGray,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
        label = "segment_text"
    )
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .pressScale(0.95f)
            .clip(RoundedCornerShape(9999.dp))
            .background(bgColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .padding(horizontal = 13.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
            maxLines = 1,
            softWrap = false,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
    }
}
