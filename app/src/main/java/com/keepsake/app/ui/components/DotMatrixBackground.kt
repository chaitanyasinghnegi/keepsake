package com.keepsake.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.keepsake.app.ui.theme.Bone
import com.keepsake.app.ui.theme.DotMatrixColorDark
import com.keepsake.app.ui.theme.MatteBlack
import com.keepsake.app.ui.theme.Terracotta
import kotlin.math.abs
import kotlin.math.sqrt

private const val MAX_RIPPLES = 8
private const val RIPPLE_DURATION_NANOS = 760_000_000L // ~760ms
private const val GOLDEN_RIPPLE_DURATION_NANOS = 1_220_000_000L // ~1220ms
private val GoldenPeak = Color(0xFFF4C95D)
private val GoldenWarm = Color(0xFFE5B84B)

/**
 * Controller exposed via [LocalDotMatrixRippleController] so celebratory actions
 * (such as completing a habit's daily goal) can trigger a rich golden wave from any coordinate.
 */
class DotMatrixRippleController(
    private val triggerFn: (origin: Offset, isGolden: Boolean) -> Unit
) {
    fun triggerGoldenRipple(origin: Offset) = triggerFn(origin, true)
    fun triggerTapRipple(origin: Offset) = triggerFn(origin, false)
}

val LocalDotMatrixRippleController = staticCompositionLocalOf {
    DotMatrixRippleController { _, _ -> }
}

/**
 * Interactive full-bleed matte black canvas with a gently drifting dot-matrix grid
 * and radial touch ripples triggered from ANYWHERE on screen.
 *
 * Uses [PointerEventPass.Initial] with `requireUnconsumed = false` so taps are observed
 * globally WITHOUT consuming clicks from cards, buttons, or scrolling containers.
 * Ripple state lives in preallocated primitive arrays for zero allocations inside `onDraw`.
 */
@Composable
fun DotMatrixBackground(
    modifier: Modifier = Modifier,
    backgroundColor: Color = MatteBlack,
    dotColor: Color = DotMatrixColorDark,
    dotSpacing: Dp = 24.dp,
    dotRadius: Dp = 1.2.dp,
    driftDurationMs: Int = 34_000,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val infiniteTransition = rememberInfiniteTransition(label = "dot_matrix_drift")
    val driftFraction = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = driftDurationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dot_matrix_offset"
    )

    // Preallocated ring buffer (zero allocations per frame inside Canvas).
    val rippleX = remember { FloatArray(MAX_RIPPLES) }
    val rippleY = remember { FloatArray(MAX_RIPPLES) }
    val rippleStartNanos = remember { LongArray(MAX_RIPPLES) }
    val rippleIsGolden = remember { BooleanArray(MAX_RIPPLES) }
    val rippleCursor = remember { intArrayOf(0) }
    val latestTriggerNanos = remember { mutableLongStateOf(0L) }
    val latestDurationNanos = remember { mutableLongStateOf(RIPPLE_DURATION_NANOS) }
    val frameTimeNanos = remember { mutableLongStateOf(0L) }

    val controller = remember {
        DotMatrixRippleController { origin, isGolden ->
            val idx = rippleCursor[0] % MAX_RIPPLES
            rippleCursor[0] = (idx + 1) % MAX_RIPPLES
            val now = System.nanoTime()
            rippleX[idx] = origin.x
            rippleY[idx] = origin.y
            rippleStartNanos[idx] = now
            rippleIsGolden[idx] = isGolden
            val duration = if (isGolden) GOLDEN_RIPPLE_DURATION_NANOS else RIPPLE_DURATION_NANOS
            if (duration > latestDurationNanos.longValue || now > latestTriggerNanos.longValue) {
                latestDurationNanos.longValue = duration
            }
            latestTriggerNanos.longValue = now
        }
    }

    // Run frame loop strictly while at least one ripple is alive.
    LaunchedEffect(latestTriggerNanos.longValue) {
        if (latestTriggerNanos.longValue == 0L) return@LaunchedEffect
        val stopAt = latestTriggerNanos.longValue + GOLDEN_RIPPLE_DURATION_NANOS + 64_000_000L
        while (true) {
            val now = withFrameNanos { it }
            frameTimeNanos.longValue = now
            if (now >= stopAt) break
        }
    }

    CompositionLocalProvider(LocalDotMatrixRippleController provides controller) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(backgroundColor)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(
                            requireUnconsumed = false,
                            pass = PointerEventPass.Initial
                        )
                        controller.triggerTapRipple(down.position)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val spacingPx = dotSpacing.toPx()
                val baseRadiusPx = dotRadius.toPx()
                if (spacingPx <= 0f) return@Canvas

                val progress = driftFraction.value
                val offsetX = progress * spacingPx
                val offsetY = progress * spacingPx
                val startX = -spacingPx + offsetX
                val startY = -spacingPx + offsetY

                val now = frameTimeNanos.longValue
                val tapMaxRadius = spacingPx * 10.5f
                val tapBandHalfWidth = spacingPx * 1.9f
                val goldenMaxRadius = spacingPx * 22f
                val goldenBandHalfWidth = spacingPx * 3.4f
                val tapWarmTint = lerp(Bone, Terracotta, 0.35f)
                val goldenTint = lerp(GoldenWarm, GoldenPeak, 0.5f)

                // Check once if any ripple is active this frame to stay ultra-cheap when idle.
                var hasActiveRipple = false
                if (now != 0L) {
                    for (i in 0 until MAX_RIPPLES) {
                        val start = rippleStartNanos[i]
                        val dur = if (rippleIsGolden[i]) GOLDEN_RIPPLE_DURATION_NANOS else RIPPLE_DURATION_NANOS
                        if (start != 0L && (now - start) in 0L until dur) {
                            hasActiveRipple = true
                            break
                        }
                    }
                }

                var y = startY
                while (y <= size.height + spacingPx) {
                    var x = startX
                    while (x <= size.width + spacingPx) {
                        if (!hasActiveRipple) {
                            drawCircle(
                                color = dotColor,
                                radius = baseRadiusPx,
                                center = Offset(x, y)
                            )
                        } else {
                            var maxTapInfluence = 0f
                            var maxGoldenInfluence = 0f
                            for (i in 0 until MAX_RIPPLES) {
                                val start = rippleStartNanos[i]
                                if (start == 0L) continue
                                val golden = rippleIsGolden[i]
                                val dur = if (golden) GOLDEN_RIPPLE_DURATION_NANOS else RIPPLE_DURATION_NANOS
                                val elapsed = now - start
                                if (elapsed < 0L || elapsed >= dur) continue

                                val t = elapsed.toFloat() / dur.toFloat()
                                val inv = 1f - t
                                val eased = 1f - inv * inv * inv
                                val maxR = if (golden) goldenMaxRadius else tapMaxRadius
                                val halfBand = if (golden) goldenBandHalfWidth else tapBandHalfWidth
                                val waveRadius = eased * maxR
                                val fadeOut = if (golden) inv * inv * 1.15f else inv * inv

                                val dx = x - rippleX[i]
                                val dy = y - rippleY[i]
                                val dist = sqrt(dx * dx + dy * dy)
                                val delta = abs(dist - waveRadius)
                                if (delta < halfBand) {
                                    val ringShape = 1f - (delta / halfBand)
                                    val influence = (ringShape * ringShape * fadeOut).coerceIn(0f, 1f)
                                    if (golden) {
                                        if (influence > maxGoldenInfluence) maxGoldenInfluence = influence
                                    } else {
                                        if (influence > maxTapInfluence) maxTapInfluence = influence
                                    }
                                }
                            }

                            when {
                                maxGoldenInfluence > 0.01f && maxGoldenInfluence >= maxTapInfluence -> {
                                    val scaledRadius = baseRadiusPx * (1f + 1.85f * maxGoldenInfluence)
                                    val blendedColor = lerp(
                                        dotColor,
                                        goldenTint.copy(alpha = 0.96f),
                                        maxGoldenInfluence.coerceIn(0f, 1f)
                                    )
                                    drawCircle(
                                        color = blendedColor,
                                        radius = scaledRadius,
                                        center = Offset(x, y)
                                    )
                                }
                                maxTapInfluence > 0.01f -> {
                                    val scaledRadius = baseRadiusPx * (1f + 1.15f * maxTapInfluence)
                                    val blendedColor = lerp(
                                        dotColor,
                                        tapWarmTint.copy(alpha = 0.85f),
                                        maxTapInfluence.coerceIn(0f, 1f)
                                    )
                                    drawCircle(
                                        color = blendedColor,
                                        radius = scaledRadius,
                                        center = Offset(x, y)
                                    )
                                }
                                else -> {
                                    drawCircle(
                                        color = dotColor,
                                        radius = baseRadiusPx,
                                        center = Offset(x, y)
                                    )
                                }
                            }
                        }
                        x += spacingPx
                    }
                    y += spacingPx
                }
            }
            content()
        }
    }
}
