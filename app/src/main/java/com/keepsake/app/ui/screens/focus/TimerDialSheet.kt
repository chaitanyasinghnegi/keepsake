package com.keepsake.app.ui.screens.focus

import android.graphics.Paint
import android.graphics.Typeface
import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.keepsake.app.ui.components.formatSeconds
import com.keepsake.app.ui.components.pressScale
import com.keepsake.app.ui.theme.Bone
import com.keepsake.app.ui.theme.HairlineBorder
import com.keepsake.app.ui.theme.Radius
import com.keepsake.app.ui.theme.Terracotta
import com.keepsake.app.ui.theme.WarmGray
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val DialSheetBg = Color(0xFF131211)
private val DialInnerBg = Color(0xFF181715)
private val WindowFill = Color(0xCC1E1C19)
private val StepperPillBg = Color(0xFF1D1B18)

private const val MIN_MINUTES = 1
private const val MAX_MINUTES = 599

fun formatMinutesAsHHMM(totalMinutes: Int): String {
    val safe = totalMinutes.coerceAtLeast(1)
    val h = safe / 60
    val m = safe % 60
    return "%02d:%02d".format(h, m)
}

/**
 * Parses either plain minutes ("90") or "HH:MM" ("1:25", "01:30").
 * Returns null if invalid.
 */
private fun parseDurationInput(raw: String): Int? {
    val cleaned = raw.trim()
    if (cleaned.isEmpty()) return null
    return if (cleaned.contains(':')) {
        val parts = cleaned.split(':')
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h < 0 || m < 0) return null
        (h * 60 + m).takeIf { it > 0 }?.coerceIn(MIN_MINUTES, MAX_MINUTES)
    } else {
        cleaned.toIntOrNull()?.takeIf { it > 0 }?.coerceIn(MIN_MINUTES, MAX_MINUTES)
    }
}

/**
 * Rotating mechanical watch-bezel timer dial picker.
 * - Live MM:SS (< 1h) <-> HH:MM:SS (>= 1h) center readout positioned slightly upward.
 * - Tap the center readout to type MM or HH:MM directly.
 * - Symmetric left Decrements (-5m, -10m, -15m, -30m, -1h) & right Increments (+5m, +10m, +15m, +30m, +1h).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerDialSheet(
    initialMinutes: Int = 25,
    onDismiss: () -> Unit,
    onAddTimer: (minutes: Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val view = LocalView.current

    var selectedMinutes by remember { mutableIntStateOf(initialMinutes.coerceIn(MIN_MINUTES, MAX_MINUTES)) }
    var targetAngleDeg by remember { mutableFloatStateOf(selectedMinutes * 6f) }
    var isDragging by remember { mutableStateOf(false) }

    var isEditingText by remember { mutableStateOf(false) }
    var textDraft by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(isEditingText) {
        if (isEditingText) {
            focusRequester.requestFocus()
        }
    }

    val animatedAngleDeg by animateFloatAsState(
        targetValue = targetAngleDeg,
        animationSpec = spring(
            dampingRatio = 0.85f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "dial_rotation"
    )
    val displayAngleDeg = if (isDragging) targetAngleDeg else animatedAngleDeg

    fun commitTextDraft() {
        val parsed = parseDurationInput(textDraft)
        if (parsed != null) {
            selectedMinutes = parsed
            targetAngleDeg = parsed * 6f
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        isEditingText = false
    }

    fun applyDelta(deltaMinutes: Int) {
        val next = (selectedMinutes + deltaMinutes).coerceIn(MIN_MINUTES, MAX_MINUTES)
        if (next != selectedMinutes) {
            selectedMinutes = next
            targetAngleDeg = next * 6f
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            view.playSoundEffect(SoundEffectConstants.CLICK)
        }
    }

    val majorLabelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            color = WarmGray.copy(alpha = 0.78f).toArgb()
        }
    }
    val activeLabelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            color = Bone.toArgb()
        }
    }

    val liveFormatted = formatSeconds(selectedMinutes * 60)
    val showsHours = selectedMinutes >= 60

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DialSheetBg,
        contentColor = Bone,
        shape = RoundedCornerShape(topStart = Radius.xl, topEnd = Radius.xl),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(Radius.full))
                    .background(Bone.copy(alpha = 0.2f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Add Timer",
                style = MaterialTheme.typography.headlineLarge,
                color = Bone
            )

            // Rotating Mechanical Watch-Bezel Dial (compact upward positioning for button breathing room)
            Box(
                modifier = Modifier.size(248.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .size(248.dp)
                        .pointerInput(Unit) {
                            var prevAngleDeg = 0f
                            detectDragGestures(
                                onDragStart = { start ->
                                    isDragging = true
                                    if (isEditingText) isEditingText = false
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    prevAngleDeg = Math.toDegrees(
                                        atan2((start.y - cy).toDouble(), (start.x - cx).toDouble())
                                    ).toFloat()
                                },
                                onDragEnd = {
                                    isDragging = false
                                    targetAngleDeg = selectedMinutes * 6f
                                },
                                onDragCancel = {
                                    isDragging = false
                                    targetAngleDeg = selectedMinutes * 6f
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    val currAngleDeg = Math.toDegrees(
                                        atan2((change.position.y - cy).toDouble(), (change.position.x - cx).toDouble())
                                    ).toFloat()
                                    var delta = currAngleDeg - prevAngleDeg
                                    if (delta > 180f) delta -= 360f
                                    if (delta < -180f) delta += 360f
                                    prevAngleDeg = currAngleDeg

                                    val nextAngle = (targetAngleDeg - delta)
                                        .coerceIn(MIN_MINUTES * 6f, MAX_MINUTES * 6f)
                                    targetAngleDeg = nextAngle

                                    val nextMin = (nextAngle / 6f).roundToInt()
                                        .coerceIn(MIN_MINUTES, MAX_MINUTES)
                                    if (nextMin != selectedMinutes) {
                                        selectedMinutes = nextMin
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        view.playSoundEffect(SoundEffectConstants.CLICK)
                                    }
                                }
                            )
                        }
                ) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val outerRadius = size.minDimension / 2f - 4.dp.toPx()
                    val tickOuterR = outerRadius - 5.dp.toPx()
                    val labelRadius = outerRadius - 29.dp.toPx()

                    drawCircle(color = DialInnerBg, radius = outerRadius, center = center)
                    drawCircle(
                        color = Bone.copy(alpha = 0.08f),
                        radius = outerRadius,
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )

                    // 60 rotating radial minute tick marks
                    for (i in 0 until 60) {
                        val isMajor = i % 5 == 0
                        val screenAngleDeg = (i * 6f) - displayAngleDeg
                        val rad = screenAngleDeg * (PI / 180.0)
                        val innerR = tickOuterR - (if (isMajor) 11.dp.toPx() else 5.5.dp.toPx())

                        val start = Offset(
                            center.x + (innerR * cos(rad)).toFloat(),
                            center.y + (innerR * sin(rad)).toFloat()
                        )
                        val end = Offset(
                            center.x + (tickOuterR * cos(rad)).toFloat(),
                            center.y + (tickOuterR * sin(rad)).toFloat()
                        )

                        val normAngle = ((screenAngleDeg % 360f) + 540f) % 360f - 180f
                        val inWindow = kotlin.math.abs(normAngle) < 4.5f

                        drawLine(
                            color = when {
                                inWindow -> Terracotta
                                isMajor -> Bone.copy(alpha = 0.55f)
                                else -> WarmGray.copy(alpha = 0.22f)
                            },
                            start = start,
                            end = end,
                            strokeWidth = if (inWindow) 2.5.dp.toPx() else if (isMajor) 1.8.dp.toPx() else 1.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // Rotating upright numeric labels (00, 05, ..., 55)
                    majorLabelPaint.textSize = 11.sp.toPx()
                    activeLabelPaint.textSize = 12.sp.toPx()
                    for (i in 0 until 60 step 5) {
                        val screenAngleDeg = (i * 6f) - displayAngleDeg
                        val rad = screenAngleDeg * (PI / 180.0)
                        val lx = center.x + (labelRadius * cos(rad)).toFloat()
                        val ly = center.y + (labelRadius * sin(rad)).toFloat()

                        val normAngle = ((screenAngleDeg % 360f) + 540f) % 360f - 180f
                        val inWindow = kotlin.math.abs(normAngle) < 12f
                        val paint = if (inWindow) activeLabelPaint else majorLabelPaint
                        val baselineOffset = -(paint.descent() + paint.ascent()) / 2f

                        drawContext.canvas.nativeCanvas.drawText(
                            "%02d".format(i),
                            lx,
                            ly + baselineOffset,
                            paint
                        )
                    }

                    // Fixed Right-Side Capsule Readout Window (3 o'clock position)
                    val windowWidth = 74.dp.toPx()
                    val windowHeight = 32.dp.toPx()
                    val windowLeft = center.x + outerRadius - windowWidth + 2.dp.toPx()
                    val windowTop = center.y - windowHeight / 2f

                    drawRoundRect(
                        color = WindowFill,
                        topLeft = Offset(windowLeft, windowTop),
                        size = Size(windowWidth, windowHeight),
                        cornerRadius = CornerRadius(windowHeight / 2f, windowHeight / 2f)
                    )
                    drawRoundRect(
                        color = Terracotta.copy(alpha = 0.85f),
                        topLeft = Offset(windowLeft, windowTop),
                        size = Size(windowWidth, windowHeight),
                        cornerRadius = CornerRadius(windowHeight / 2f, windowHeight / 2f),
                        style = Stroke(width = 1.25.dp.toPx())
                    )

                    val tipX = windowLeft + windowWidth - 10.dp.toPx()
                    val edgeX = windowLeft + windowWidth - 3.dp.toPx()
                    val notchPath = Path().apply {
                        moveTo(tipX, center.y)
                        lineTo(edgeX, center.y - 4.dp.toPx())
                        lineTo(edgeX, center.y + 4.dp.toPx())
                        close()
                    }
                    drawPath(path = notchPath, color = Terracotta)

                    activeLabelPaint.textSize = 15.sp.toPx()
                    val minuteDisplay = "%02d".format(selectedMinutes % 60)
                    val winTextOffset = -(activeLabelPaint.descent() + activeLabelPaint.ascent()) / 2f
                    drawContext.canvas.nativeCanvas.drawText(
                        minuteDisplay,
                        windowLeft + windowWidth * 0.42f,
                        center.y + winTextOffset,
                        activeLabelPaint
                    )
                }

                // Tappable Center Readout positioned slightly upward for clean spacing
                Box(
                    modifier = Modifier
                        .offset(y = (-12).dp)
                        .clip(RoundedCornerShape(Radius.md))
                        .clickable {
                            if (!isEditingText) {
                                textDraft = formatMinutesAsHHMM(selectedMinutes)
                                isEditingText = true
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isEditingText) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            BasicTextField(
                                value = textDraft,
                                onValueChange = { input ->
                                    if (input.length <= 5 && input.all { it.isDigit() || it == ':' }) {
                                        textDraft = input
                                    }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(onDone = { commitTextDraft() }),
                                textStyle = MaterialTheme.typography.headlineMedium.copy(
                                    color = Bone,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                    textAlign = TextAlign.Center
                                ),
                                cursorBrush = SolidColor(Terracotta),
                                modifier = Modifier
                                    .width(96.dp)
                                    .focusRequester(focusRequester)
                            )
                            Text(
                                text = "MM or HH:MM",
                                style = MaterialTheme.typography.labelSmall,
                                color = Terracotta
                            )
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = liveFormatted,
                                style = (if (showsHours) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge).copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = Bone,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = "Tap to type",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmGray.copy(alpha = 0.72f),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Symmetric Left Decrements & Right Increments Grid (larger comfortable pills)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Left column: Decrements
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TimerStepPill("-5m", Modifier.weight(1f)) { applyDelta(-5) }
                        TimerStepPill("-10m", Modifier.weight(1f)) { applyDelta(-10) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TimerStepPill("-15m", Modifier.weight(1f)) { applyDelta(-15) }
                        TimerStepPill("-30m", Modifier.weight(1f)) { applyDelta(-30) }
                    }
                    TimerStepPill("-1h", Modifier.fillMaxWidth()) { applyDelta(-60) }
                }

                // Right column: Increments
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TimerStepPill("+5m", Modifier.weight(1f)) { applyDelta(5) }
                        TimerStepPill("+10m", Modifier.weight(1f)) { applyDelta(10) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TimerStepPill("+15m", Modifier.weight(1f)) { applyDelta(15) }
                        TimerStepPill("+30m", Modifier.weight(1f)) { applyDelta(30) }
                    }
                    TimerStepPill("+1h", Modifier.fillMaxWidth()) { applyDelta(60) }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Save Action Button
            Box(
                modifier = Modifier
                    .pressScale(0.97f)
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(Radius.full))
                    .background(Terracotta)
                    .clickable {
                        if (isEditingText) commitTextDraft()
                        onAddTimer(selectedMinutes)
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Add Timer ($liveFormatted)",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = Bone,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun TimerStepPill(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .pressScale(0.93f)
            .height(42.dp)
            .clip(RoundedCornerShape(Radius.md))
            .background(StepperPillBg)
            .border(1.dp, HairlineBorder, RoundedCornerShape(Radius.md))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFeatureSettings = "tnum"
            ),
            color = Bone,
            maxLines = 1,
            softWrap = false
        )
    }
}
