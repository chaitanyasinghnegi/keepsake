package com.keepsake.app.ui.screens.events

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.keepsake.app.data.db.entities.EventEntity
import com.keepsake.app.ui.components.GlassCard
import com.keepsake.app.ui.components.SegmentedPill
import com.keepsake.app.ui.components.SelectionActionBar
import com.keepsake.app.ui.components.editorialEnter
import com.keepsake.app.ui.components.pressScale
import com.keepsake.app.ui.theme.Bone
import com.keepsake.app.ui.theme.GlassBorderDark
import com.keepsake.app.ui.theme.GlassSurfaceDark
import com.keepsake.app.ui.theme.MonoSmall
import com.keepsake.app.ui.theme.SurfaceContainerHigh
import com.keepsake.app.ui.theme.Terracotta
import com.keepsake.app.ui.theme.WarmGray
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun EventsScreen(
    onSwitchToStories: () -> Unit,
    modifier: Modifier = Modifier,
    initialEditEventId: String? = null,
    onConsumeInitialEdit: () -> Unit = {},
    viewModel: EventsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var calendarExpanded by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf<LocalDate?>(null) }
    var showSheet by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<EventEntity?>(null) }
    var prefilledDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val inSelectionMode = selectedIds.isNotEmpty()

    BackHandler(enabled = inSelectionMode) {
        selectedIds = emptySet()
    }

    LaunchedEffect(initialEditEventId) {
        if (initialEditEventId != null) {
            editingEvent = viewModel.getEventById(initialEditEventId)
            showSheet = true
            onConsumeInitialEdit()
        }
    }

    val visibleEvents = remember(state.upcomingEvents, selectedDate) {
        val filterDate = selectedDate
        if (filterDate == null) state.upcomingEvents
        else state.upcomingEvents.filter { it.occurrenceDate == filterDate }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 24.dp,
                bottom = 128.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                if (inSelectionMode) {
                    SelectionActionBar(
                        selectedCount = selectedIds.size,
                        allSelected = selectedIds.size == visibleEvents.size && visibleEvents.isNotEmpty(),
                        onCancel = { selectedIds = emptySet() },
                        onSelectAll = {
                            selectedIds = if (selectedIds.size == visibleEvents.size) {
                                emptySet()
                            } else {
                                visibleEvents.map { it.eventId }.toSet()
                            }
                        },
                        onDelete = {
                            val count = selectedIds.size
                            viewModel.deleteMany(selectedIds)
                            selectedIds = emptySet()
                            scope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                snackbarHostState.showSnackbar("Moved $count ${if (count == 1) "event" else "events"} to Trash")
                            }
                        }
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = state.greeting,
                            style = MaterialTheme.typography.displayMedium,
                            color = Bone
                        )
                        SegmentedPill(
                            firstLabel = "Stories",
                            secondLabel = "Events",
                            selectedIndex = 1,
                            onSelect = { index ->
                                if (index == 0) onSwitchToStories()
                            }
                        )
                    }
                }
            }

            if (!inSelectionMode) {
                item {
                    ExpandableCalendarCard(
                        monthHeader = state.monthHeader,
                        weekdays = state.weekdayLabels,
                        weeks = if (calendarExpanded) state.fullMonthWeeks else listOf(state.compactWeek),
                        expanded = calendarExpanded,
                        selectedDate = selectedDate,
                        onToggleExpand = { calendarExpanded = !calendarExpanded },
                        onSwipeNext = {
                            if (calendarExpanded) viewModel.shiftMonth(1) else viewModel.shiftWeek(1)
                        },
                        onSwipePrev = {
                            if (calendarExpanded) viewModel.shiftMonth(-1) else viewModel.shiftWeek(-1)
                        },
                        onSelectDay = { cell ->
                            if (cell.hasEvent) {
                                selectedDate = if (selectedDate == cell.date) null else cell.date
                            } else {
                                editingEvent = null
                                prefilledDate = cell.date.toString()
                                showSheet = true
                            }
                        }
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val activeFilter = selectedDate
                    Text(
                        text = if (activeFilter != null) {
                            activeFilter.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH))
                                .uppercase(Locale.ENGLISH)
                        } else {
                            "UPCOMING COUNTDOWNS"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmGray
                    )
                    if (activeFilter != null) {
                        Text(
                            text = "Show all",
                            style = MaterialTheme.typography.labelSmall,
                            color = Terracotta,
                            modifier = Modifier.clickable { selectedDate = null }
                        )
                    }
                }
            }

            if (!state.isLoading && visibleEvents.isEmpty()) {
                item {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressScale(0.97f)
                            .clickable {
                                editingEvent = null
                                prefilledDate = (selectedDate ?: LocalDate.now()).toString()
                                showSheet = true
                            },
                        contentPadding = PaddingValues(28.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "No upcoming events",
                                style = MaterialTheme.typography.titleMedium,
                                color = Bone
                            )
                            Text(
                                text = "Tap here or + to add a birthday, exam, appointment, or countdown.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = WarmGray,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(visibleEvents, key = { it.eventId }) { event ->
                    val isSelected = event.eventId in selectedIds
                    EventCountdownCard(
                        event = event,
                        isSelected = isSelected,
                        inSelectionMode = inSelectionMode,
                        onClick = {
                            if (inSelectionMode) {
                                selectedIds = if (isSelected) selectedIds - event.eventId else selectedIds + event.eventId
                            } else {
                                editingEvent = event.entity
                                prefilledDate = event.entity.startDate
                                showSheet = true
                            }
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            selectedIds = if (isSelected) selectedIds - event.eventId else selectedIds + event.eventId
                        }
                    )
                }
            }
        }

        if (!inSelectionMode) {
            FloatingActionButton(
                onClick = {
                    editingEvent = null
                    prefilledDate = (selectedDate ?: LocalDate.now()).toString()
                    showSheet = true
                },
                shape = CircleShape,
                containerColor = Terracotta,
                contentColor = Bone,
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = 8.dp,
                    pressedElevation = 4.dp
                ),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 108.dp)
                    .size(56.dp)
                    .shadow(
                        elevation = 10.dp,
                        shape = CircleShape,
                        spotColor = Terracotta,
                        ambientColor = Terracotta
                    )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Create new event",
                    modifier = Modifier.size(26.dp)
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
                shape = RoundedCornerShape(16.dp)
            )
        }
    }

    if (showSheet) {
        EventFormSheet(
            existing = editingEvent,
            defaultDate = prefilledDate,
            onDismiss = { showSheet = false },
            onSave = { title, startDate, allDay, startTime, category, recFreq, recInterval, recUntil, location, notes ->
                viewModel.saveEvent(
                    existingId = editingEvent?.id,
                    title = title,
                    startDate = startDate,
                    allDay = allDay,
                    startTime = startTime,
                    category = category,
                    recFreq = recFreq,
                    recInterval = recInterval,
                    recUntil = recUntil,
                    location = location,
                    notes = notes
                )
                showSheet = false
            },
            onDelete = editingEvent?.let { ev ->
                {
                    viewModel.deleteEvent(ev.id)
                    showSheet = false
                }
            }
        )
    }
}

@Composable
private fun ExpandableCalendarCard(
    monthHeader: String,
    weekdays: List<String>,
    weeks: List<List<CalendarDayCellUi>>,
    expanded: Boolean,
    selectedDate: LocalDate?,
    onToggleExpand: () -> Unit,
    onSwipeNext: () -> Unit,
    onSwipePrev: () -> Unit,
    onSelectDay: (CalendarDayCellUi) -> Unit
) {
    val swipeDirection = remember { mutableStateOf(1) }
    val pageKey = remember(monthHeader, weeks, expanded) {
        "${if (expanded) "M" else "W"}_${monthHeader}_${weeks.firstOrNull()?.firstOrNull()?.date}"
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = 0.8f,
                    stiffness = 360f
                )
            )
            .pointerInput(expanded) {
                var totalDrag = 0f
                detectHorizontalDragGestures(
                    onDragStart = { totalDrag = 0f },
                    onHorizontalDrag = { _, dragAmount -> totalDrag += dragAmount },
                    onDragEnd = {
                        when {
                            totalDrag < -72f -> {
                                swipeDirection.value = 1
                                onSwipeNext()
                            }
                            totalDrag > 72f -> {
                                swipeDirection.value = -1
                                onSwipePrev()
                            }
                        }
                        totalDrag = 0f
                    }
                )
            },
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = monthHeader,
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmGray
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (expanded) "Collapse calendar" else "Expand month calendar",
                        tint = WarmGray,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(color = Terracotta, label = "Event")
                    LegendDot(color = WarmGray, label = "Story")
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                weekdays.forEach { day ->
                    Text(
                        text = day,
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmGray,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            AnimatedContent(
                targetState = pageKey to weeks,
                transitionSpec = {
                    val dir = swipeDirection.value
                    (slideInHorizontally(tween(220)) { width -> dir * width / 3 } + fadeIn(tween(180))) togetherWith
                        (slideOutHorizontally(tween(180)) { width -> -dir * width / 3 } + fadeOut(tween(120)))
                },
                label = "calendar_swipe_transition"
            ) { (_, targetWeeks) ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    targetWeeks.forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            week.forEach { cell ->
                                val isSelected = selectedDate == cell.date
                                CalendarDayItem(
                                    cell = cell,
                                    isHighlighted = cell.isToday || isSelected,
                                    onClick = { onSelectDay(cell) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(top = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(32.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(9999.dp))
                        .background(Bone.copy(alpha = 0.22f))
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = WarmGray
        )
    }
}

@Composable
private fun CalendarDayItem(
    cell: CalendarDayCellUi,
    isHighlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .pressScale(0.9f)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .then(
                    when {
                        cell.isToday -> Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Terracotta)
                        isHighlighted -> Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(GlassSurfaceDark)
                            .border(1.dp, Terracotta.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                        else -> Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = cell.label,
                style = MonoSmall,
                color = when {
                    cell.isToday -> Bone
                    cell.isCurrentMonth -> Bone
                    else -> WarmGray.copy(alpha = 0.5f)
                }
            )
        }

        Row(
            modifier = Modifier.height(6.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (cell.hasEvent) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(Terracotta)
                )
            }
            if (cell.hasStory) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(WarmGray)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EventCountdownCard(
    event: EventOccurrenceUi,
    isSelected: Boolean,
    inSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .editorialEnter()
            .pressScale(0.97f)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        borderColor = if (isSelected) Terracotta else null,
        borderWidth = if (isSelected) 1.5.dp else 0.75.dp,
        containerColor = if (isSelected) Terracotta.copy(alpha = 0.08f) else Color.Transparent,
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val badgeShape = RoundedCornerShape(16.dp)
            Column(
                modifier = Modifier
                    .width(96.dp)
                    .clip(badgeShape)
                    .background(if (event.isToday) Terracotta else GlassSurfaceDark)
                    .then(
                        if (!event.isToday) Modifier.border(0.75.dp, GlassBorderDark, badgeShape) else Modifier
                    )
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = event.countdownPrimary,
                    style = if (event.isToday) {
                        MaterialTheme.typography.labelLarge
                    } else {
                        MaterialTheme.typography.labelMedium
                    },
                    color = Bone,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = event.countdownSecondary,
                    style = MonoSmall,
                    color = if (event.isToday) Bone.copy(alpha = 0.9f) else WarmGray,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = event.category.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (event.isToday) Terracotta else WarmGray.copy(alpha = 0.78f)
                    )

                    if (inSelectionMode) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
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
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    } else if (event.repeats) {
                        Icon(
                            imageVector = Icons.Rounded.Repeat,
                            contentDescription = "Repeats",
                            tint = WarmGray.copy(alpha = 0.7f),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Bone
                )
                Text(
                    text = event.subtitle,
                    style = MonoSmall,
                    color = WarmGray
                )
            }
        }
    }
}
