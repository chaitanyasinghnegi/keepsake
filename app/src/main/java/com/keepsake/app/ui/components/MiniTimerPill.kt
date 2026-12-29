package com.keepsake.app.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.keepsake.app.ui.theme.Bone
import com.keepsake.app.ui.theme.MonoSmall
import com.keepsake.app.ui.theme.Terracotta
import com.keepsake.app.ui.theme.WarmGray

/**
 * Compact floating mini-timer pill docked above [KeepsakeBottomBar]
 * while a Pomodoro session is running on another tab.
 */
@Composable
fun MiniTimerPill(
    remainingSeconds: Int,
    isRunning: Boolean,
    onTogglePause: () -> Unit,
    onOpenTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillShape = RoundedCornerShape(9999.dp)
    val pulse = rememberInfiniteTransition(label = "mini_timer_pulse")
    val dotAlpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mini_timer_dot_alpha"
    )

    GlassCard(
        modifier = modifier
            .pressScale(0.96f)
            .clickable(onClick = onOpenTimer),
        shape = pillShape,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .graphicsLayer { alpha = if (isRunning) dotAlpha else 0.6f }
                    .clip(CircleShape)
                    .background(Terracotta)
            )
            Text(
                text = formatSeconds(remainingSeconds),
                style = MonoSmall,
                color = Bone
            )
            Text(
                text = "·",
                style = MonoSmall,
                color = WarmGray
            )
            Row(
                modifier = Modifier
                    .pressScale(0.92f)
                    .clip(RoundedCornerShape(9999.dp))
                    .clickable(onClick = onTogglePause)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isRunning) "Pause timer" else "Resume timer",
                    tint = Bone,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = if (isRunning) "Pause" else "Resume",
                    style = MaterialTheme.typography.labelMedium,
                    color = Bone
                )
            }
        }
    }
}

fun formatSeconds(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val hours = safe / 3600
    val mins = (safe % 3600) / 60
    val secs = safe % 60
    return if (hours > 0) {
        "%02d:%02d:%02d".format(hours, mins, secs)
    } else {
        "%02d:%02d".format(mins, secs)
    }
}
