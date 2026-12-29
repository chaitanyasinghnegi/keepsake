package com.keepsake.app.ui.screens.focus

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.keepsake.app.data.db.entities.HabitEntity
import com.keepsake.app.ui.components.GlassCard
import com.keepsake.app.ui.components.LocalDotMatrixRippleController
import com.keepsake.app.ui.components.SegmentedPill
import com.keepsake.app.ui.components.formatSeconds
import com.keepsake.app.ui.components.pressScale
import com.keepsake.app.ui.theme.Bone
import com.keepsake.app.ui.theme.GlassBorderDark
import com.keepsake.app.ui.theme.GlassSurfaceDark
import com.keepsake.app.ui.theme.HairlineBorder
import com.keepsake.app.ui.theme.MonoSmall
import com.keepsake.app.ui.theme.Radius
import com.keepsake.app.ui.theme.SurfaceContainerHigh
import com.keepsake.app.ui.theme.Terracotta
import com.keepsake.app.ui.theme.WarmGray
import kotlinx.coroutines.launch

@Composable
fun FocusScreen(
    focusMode: Int,
    onFocusModeChange: (Int) -> Unit,
    selectedPresetMinutes: Int,
    onPresetSelected: (Int) -> Unit,
    totalSeconds: Int,
    remainingSeconds: Int,
    isRunning: Boolean,
    onToggleRunning: () -> Unit,
    onResetTimer: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FocusViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val rippleController = LocalDotMatrixRippleController.current

    var showHabitSheet by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var showDialSheet by remember { mutableStateOf(false) }

    var selectedHabitIds by remember { mutableStateOf(setOf<String>()) }
    val inHabitSelectionMode = focusMode == 0 && selectedHabitIds.isNotEmpty()

    BackHandler(enabled = inHabitSelectionMode) {
        selectedHabitIds = emptySet()
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Header OR contextual multi-select bar for Habits
            AnimatedContent(
                targetState = inHabitSelectionMode,
                transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                label = "focus_header_mode"
            ) { selecting ->
                if (selecting) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .pressScale(0.9f)
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(GlassSurfaceDark)
                                    .border(1.dp, HairlineBorder, CircleShape)
                                    .clickable { selectedHabitIds = emptySet() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Cancel selection",
                                    tint = Bone,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = "${selectedHabitIds.size} selected",
                                style = MaterialTheme.typography.titleLarge,
                                color = Bone,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .pressScale(0.9f)
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(GlassSurfaceDark)
                                    .border(1.dp, HairlineBorder, CircleShape)
                                    .clickable {
                                        selectedHabitIds = state.habits.map { it.id }.toSet()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DoneAll,
                                    contentDescription = "Select all habits",
                                    tint = Bone,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .pressScale(0.94f)
                                    .clip(RoundedCornerShape(Radius.full))
                                    .background(Terracotta)
                                    .clickable {
                                        val count = selectedHabitIds.size
                                        viewModel.deleteHabits(selectedHabitIds)
                                        selectedHabitIds = emptySet()
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                "Deleted $count ${if (count == 1) "habit" else "habits"}"
                                            )
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete selected habits",
                                    tint = Bone,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "Delete",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Bone
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Focus",
                            style = MaterialTheme.typography.displayMedium,
                            color = Bone,
                            maxLines = 1,
                            softWrap = false
                        )
                        SegmentedPill(
                            firstLabel = "Habits",
                            secondLabel = "Timer",
                            selectedIndex = focusMode,
                            onSelect = onFocusModeChange
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = focusMode,
                transitionSpec = {
                    (fadeIn(tween(200)) + scaleIn(initialScale = 0.98f, animationSpec = tween(220))) togetherWith
                        fadeOut(tween(140))
                },
                label = "focus_mode_transition",
                modifier = Modifier.weight(1f)
            ) { mode ->
                if (mode == 0) {
                    HabitsContent(
                        state = state,
                        selectedIds = selectedHabitIds,
                        inSelectionMode = inHabitSelectionMode,
                        onAddHabit = {
                            editingHabit = null
                            showHabitSheet = true
                        },
                        onToggleOrIncrement = { habit, origin ->
                            val willCompleteGoal = if (habit.targetCount <= 1) {
                                !habit.completedToday
                            } else {
                                habit.todayCount == habit.targetCount - 1
                            }
                            if (willCompleteGoal) {
                                rippleController.triggerGoldenRipple(origin)
                            }
                            viewModel.toggleOrIncrementHabit(habit)
                        },
                        onDecrementHabit = { viewModel.decrementHabit(it) },
                        onHabitClick = { habit ->
                            if (inHabitSelectionMode) {
                                selectedHabitIds = if (habit.id in selectedHabitIds) {
                                    selectedHabitIds - habit.id
                                } else {
                                    selectedHabitIds + habit.id
                                }
                            } else {
                                editingHabit = habit.entity
                                showHabitSheet = true
                            }
                        },
                        onHabitLongClick = { habit ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            selectedHabitIds = if (habit.id in selectedHabitIds) {
                                selectedHabitIds - habit.id
                            } else {
                                selectedHabitIds + habit.id
                            }
                        }
                    )
                } else {
                    TimerContent(
                        presetMinutes = state.timerPresetMinutes,
                        selectedPresetMinutes = selectedPresetMinutes,
                        onPresetSelected = onPresetSelected,
                        onDeletePresets = { toDelete ->
                            viewModel.deleteTimerPresets(toDelete)
                            if (selectedPresetMinutes in toDelete) {
                                val fallback = state.timerPresetMinutes
                                    .firstOrNull { it !in toDelete }
                                    ?: 25
                                onPresetSelected(fallback)
                            }
                        },
                        onAddCustomPreset = { showDialSheet = true },
                        totalSeconds = totalSeconds,
                        remainingSeconds = remainingSeconds,
                        isRunning = isRunning,
                        onToggleRunning = onToggleRunning,
                        onResetTimer = onResetTimer
                    )
                }
            }
        }

        // Floating + FAB only shown in Habits view when not selecting
        if (focusMode == 0 && !inHabitSelectionMode) {
            FloatingActionButton(
                onClick = {
                    editingHabit = null
                    showHabitSheet = true
                },
                shape = CircleShape,
                containerColor = Terracotta,
                contentColor = Bone,
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = 2.dp,
                    pressedElevation = 1.dp
                ),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 104.dp)
                    .size(54.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add new habit",
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 96.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = SurfaceContainerHigh,
                contentColor = Bone,
                shape = RoundedCornerShape(Radius.lg)
            )
        }
    }

    if (showHabitSheet) {
        HabitFormSheet(
            existing = editingHabit,
            onDismiss = { showHabitSheet = false },
            onSave = { title, frequencyType, targetCount, scheduleDay ->
                viewModel.saveHabit(
                    existingId = editingHabit?.id,
                    title = title,
                    frequencyType = frequencyType,
                    targetCount = targetCount,
                    scheduleDay = scheduleDay
                )
                showHabitSheet = false
            },
            onDelete = editingHabit?.let { entity ->
                {
                    viewModel.deleteHabit(entity.id)
                    showHabitSheet = false
                }
            }
        )
    }

    if (showDialSheet) {
        TimerDialSheet(
            initialMinutes = selectedPresetMinutes,
            onDismiss = { showDialSheet = false },
            onAddTimer = { minutes ->
                viewModel.addTimerPreset(minutes)
                onPresetSelected(minutes)
                showDialSheet = false
            }
        )
    }
}

@Composable
private fun HabitsContent(
    state: FocusUiState,
    selectedIds: Set<String>,
    inSelectionMode: Boolean,
    onAddHabit: () -> Unit,
    onToggleOrIncrement: (HabitItemUi, Offset) -> Unit,
    onDecrementHabit: (HabitItemUi) -> Unit,
    onHabitClick: (HabitItemUi) -> Unit,
    onHabitLongClick: (HabitItemUi) -> Unit
) {
    val dueTotal = state.dueHabitsCount
    val doneCount = state.todayCompletedCount
    val targetFraction = if (dueTotal > 0) doneCount.toFloat() / dueTotal else 0f
    val progressFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 220),
        label = "habit_progress"
    )
    val percent = (targetFraction * 100).toInt()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 0.dp,
            bottom = 128.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Daily progress summary strip (counts only habits due today)
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(Radius.lg),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (dueTotal == 0) {
                                if (state.habits.isEmpty()) "No habits tracked yet" else "No habits due today"
                            } else {
                                "$doneCount of $dueTotal completed today"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Bone,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "$percent%",
                            style = MonoSmall,
                            color = WarmGray,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(Radius.full))
                            .background(WarmGray.copy(alpha = 0.20f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressFraction)
                                .height(6.dp)
                                .clip(RoundedCornerShape(Radius.full))
                                .background(Terracotta)
                        )
                    }
                }
            }
        }

        if (!state.isLoading && state.habits.isEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pressScale(0.985f)
                        .clickable(onClick = onAddHabit),
                    shape = RoundedCornerShape(Radius.lg),
                    contentPadding = PaddingValues(28.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = Terracotta,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Tap to add your daily habit",
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmGray,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            // Unified shadcn-style grouped card with crisp hairline dividers
            item(key = "habits_grouped_card") {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(Radius.lg),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        state.habits.forEachIndexed { idx, habit ->
                            if (idx > 0) {
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = GlassBorderDark
                                )
                            }
                            HabitGroupedRow(
                                habit = habit,
                                isSelected = habit.id in selectedIds,
                                inSelectionMode = inSelectionMode,
                                onClick = { onHabitClick(habit) },
                                onLongClick = { onHabitLongClick(habit) },
                                onToggleOrIncrement = { origin -> onToggleOrIncrement(habit, origin) },
                                onDecrement = { onDecrementHabit(habit) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HabitGroupedRow(
    habit: HabitItemUi,
    isSelected: Boolean,
    inSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleOrIncrement: (Offset) -> Unit,
    onDecrement: () -> Unit
) {
    val isCounter = habit.targetCount > 1
    var actionButtonCenter by remember { mutableStateOf(Offset.Zero) }
    val counterFraction by animateFloatAsState(
        targetValue = (habit.todayCount.toFloat() / habit.targetCount.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 200),
        label = "habit_counter_progress"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (habit.isDueToday || isSelected) 1f else 0.55f)
            .background(if (isSelected) Terracotta.copy(alpha = 0.12f) else Color.Transparent)
            .then(
                if (isSelected) Modifier.border(1.dp, Terracotta) else Modifier
            )
            .pressScale(0.985f)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = habit.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Bone,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(Radius.full))
                            .background(
                                if (habit.completedToday) Terracotta.copy(alpha = 0.25f) else GlassSurfaceDark
                            )
                            .border(1.dp, GlassBorderDark, RoundedCornerShape(Radius.full))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "${habit.streakDays}d",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (habit.completedToday) Bone else WarmGray,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (habit.isDueToday) habit.cadenceLabel else "${habit.cadenceLabel} · Off day",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmGray.copy(alpha = 0.78f),
                        maxLines = 1,
                        softWrap = false
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        habit.last7Days.forEach { done ->
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .then(
                                        if (done) {
                                            Modifier.background(Terracotta)
                                        } else {
                                            Modifier.border(1.dp, WarmGray.copy(alpha = 0.35f), CircleShape)
                                        }
                                    )
                            )
                        }
                    }
                }
            }

            if (inSelectionMode) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .then(
                            if (isSelected) {
                                Modifier.background(Terracotta)
                            } else {
                                Modifier.border(1.5.dp, Bone.copy(alpha = 0.45f), CircleShape)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = Bone,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            } else if (isCounter) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Minus button (clamped at 0)
                    Box(
                        modifier = Modifier
                            .pressScale(0.86f)
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(GlassSurfaceDark)
                            .border(1.dp, HairlineBorder, CircleShape)
                            .clickable(enabled = habit.todayCount > 0, onClick = onDecrement)
                            .alpha(if (habit.todayCount > 0) 1f else 0.4f),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Decrement ${habit.title}",
                            tint = Bone,
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(Radius.full))
                            .background(
                                if (habit.completedToday) Terracotta.copy(alpha = 0.22f) else GlassSurfaceDark
                            )
                            .border(1.dp, HairlineBorder, RoundedCornerShape(Radius.full))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${habit.todayCount}/${habit.targetCount}",
                            style = MonoSmall,
                            color = if (habit.completedToday) Bone else WarmGray,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Box(
                        modifier = Modifier
                            .pressScale(0.88f)
                            .size(34.dp)
                            .onGloballyPositioned { coords ->
                                val pos = coords.positionInRoot()
                                actionButtonCenter = Offset(
                                    pos.x + coords.size.width / 2f,
                                    pos.y + coords.size.height / 2f
                                )
                            }
                            .clip(CircleShape)
                            .then(
                                if (habit.completedToday) {
                                    Modifier.background(Terracotta)
                                } else {
                                    Modifier.border(1.5.dp, Bone.copy(alpha = 0.45f), CircleShape)
                                }
                            )
                            .clickable { onToggleOrIncrement(actionButtonCenter) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (habit.completedToday) Icons.Rounded.Check else Icons.Rounded.Add,
                            contentDescription = if (habit.completedToday) "Completed ${habit.title}" else "Increment ${habit.title}",
                            tint = Bone,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else {
                // Binary one-tap circular check button
                Box(
                    modifier = Modifier
                        .pressScale(0.88f)
                        .size(38.dp)
                        .onGloballyPositioned { coords ->
                            val pos = coords.positionInRoot()
                            actionButtonCenter = Offset(
                                pos.x + coords.size.width / 2f,
                                pos.y + coords.size.height / 2f
                            )
                        }
                        .clip(CircleShape)
                        .then(
                            if (habit.completedToday) {
                                Modifier.background(Terracotta)
                            } else {
                                Modifier.border(1.5.dp, Bone.copy(alpha = 0.40f), CircleShape)
                            }
                        )
                        .clickable { onToggleOrIncrement(actionButtonCenter) },
                    contentAlignment = Alignment.Center
                ) {
                    if (habit.completedToday) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Mark ${habit.title} incomplete",
                            tint = Bone,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        if (isCounter) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(WarmGray.copy(alpha = 0.14f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(counterFraction)
                        .height(2.5.dp)
                        .background(Terracotta)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TimerContent(
    presetMinutes: List<Int>,
    selectedPresetMinutes: Int,
    onPresetSelected: (Int) -> Unit,
    onDeletePresets: (Set<Int>) -> Unit,
    onAddCustomPreset: () -> Unit,
    totalSeconds: Int,
    remainingSeconds: Int,
    isRunning: Boolean,
    onToggleRunning: () -> Unit,
    onResetTimer: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var selectedForDelete by remember { mutableStateOf(setOf<Int>()) }
    val inSelectionMode = selectedForDelete.isNotEmpty()

    val targetProgress = if (totalSeconds > 0) {
        remainingSeconds.toFloat() / totalSeconds.toFloat()
    } else {
        0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 300),
        label = "timer_ring_progress"
    )
    val showsHours = remainingSeconds >= 3600

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 124.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        GlassCard(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .size(256.dp),
            shape = CircleShape,
            contentPadding = PaddingValues(0.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    val strokeWidth = 4.dp.toPx()
                    val diameter = size.minDimension - strokeWidth
                    val topLeft = Offset(
                        (size.width - diameter) / 2f,
                        (size.height - diameter) / 2f
                    )
                    val arcSize = Size(diameter, diameter)

                    drawArc(
                        color = WarmGray.copy(alpha = 0.25f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )

                    drawArc(
                        color = Terracotta,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = formatSeconds(remainingSeconds),
                        style = (if (showsHours) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displayLarge).copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Bone,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = if (isRunning) "IN FOCUS" else "FOCUS SESSION",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmGray
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Horizontal sliding row of HH:MM preset pills (long-press to select & delete)
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(presetMinutes, key = { it }) { minutes ->
                val isMarkedDelete = minutes in selectedForDelete
                val isActive = !inSelectionMode && minutes == selectedPresetMinutes
                Box(
                    modifier = Modifier
                        .pressScale(0.95f)
                        .clip(RoundedCornerShape(Radius.full))
                        .background(
                            when {
                                isMarkedDelete -> Terracotta.copy(alpha = 0.25f)
                                isActive -> Terracotta
                                else -> GlassSurfaceDark
                            }
                        )
                        .then(
                            when {
                                isMarkedDelete -> Modifier.border(1.5.dp, Terracotta, RoundedCornerShape(Radius.full))
                                !isActive -> Modifier.border(1.dp, GlassBorderDark, RoundedCornerShape(Radius.full))
                                else -> Modifier
                            }
                        )
                        .combinedClickable(
                            onClick = {
                                if (inSelectionMode) {
                                    selectedForDelete = if (isMarkedDelete) {
                                        selectedForDelete - minutes
                                    } else {
                                        selectedForDelete + minutes
                                    }
                                } else {
                                    onPresetSelected(minutes)
                                }
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                selectedForDelete = if (isMarkedDelete) {
                                    selectedForDelete - minutes
                                } else {
                                    selectedForDelete + minutes
                                }
                            }
                        )
                        .padding(horizontal = 22.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = formatMinutesAsHHMM(minutes),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (isActive || isMarkedDelete) Bone else WarmGray,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Always-visible "+ Add Timer" button OR contextual Delete action bar when long-pressed
        AnimatedContent(
            targetState = inSelectionMode,
            transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
            label = "timer_preset_action"
        ) { deleting ->
            if (deleting) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(Radius.full))
                        .background(GlassSurfaceDark)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(Radius.full))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${selectedForDelete.size} selected",
                        style = MaterialTheme.typography.labelMedium,
                        color = Bone,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                    Box(
                        modifier = Modifier
                            .pressScale(0.92f)
                            .size(30.dp)
                            .clip(CircleShape)
                            .clickable { selectedForDelete = emptySet() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cancel selection",
                            tint = WarmGray,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .pressScale(0.94f)
                            .clip(RoundedCornerShape(Radius.full))
                            .background(Terracotta)
                            .clickable {
                                onDeletePresets(selectedForDelete)
                                selectedForDelete = emptySet()
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete selected timers",
                            tint = Bone,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Delete",
                            style = MaterialTheme.typography.labelMedium,
                            color = Bone
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .pressScale(0.95f)
                        .clip(RoundedCornerShape(Radius.full))
                        .background(GlassSurfaceDark)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(Radius.full))
                        .clickable(onClick = onAddCustomPreset)
                        .padding(horizontal = 18.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add timer",
                        tint = Bone,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "Add Timer",
                        style = MaterialTheme.typography.labelLarge,
                        color = Bone,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(26.dp))

        // Control Row: Subtle Glass Reset + Prominent Terracotta Play/Pause
        Row(
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .pressScale(0.92f)
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(GlassSurfaceDark)
                    .border(1.dp, GlassBorderDark, CircleShape)
                    .clickable(onClick = onResetTimer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = "Reset timer",
                    tint = Bone,
                    modifier = Modifier.size(22.dp)
                )
            }

            Box(
                modifier = Modifier
                    .pressScale(0.93f)
                    .size(64.dp)
                    .shadow(
                        elevation = 10.dp,
                        shape = CircleShape,
                        spotColor = Terracotta,
                        ambientColor = Terracotta
                    )
                    .clip(CircleShape)
                    .background(Terracotta)
                    .clickable(onClick = onToggleRunning),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isRunning) "Pause focus session" else "Start focus session",
                    tint = Bone,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}
