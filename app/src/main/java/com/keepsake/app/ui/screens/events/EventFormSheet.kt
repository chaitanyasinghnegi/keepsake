package com.keepsake.app.ui.screens.events

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import com.keepsake.app.data.db.entities.EventEntity
import com.keepsake.app.ui.components.SegmentedPill
import com.keepsake.app.ui.components.pressScale
import com.keepsake.app.ui.theme.Bone
import com.keepsake.app.ui.theme.GlassBorderDark
import com.keepsake.app.ui.theme.GlassSurfaceDark
import com.keepsake.app.ui.theme.MonoSmall
import com.keepsake.app.ui.theme.SurfaceContainerHigh
import com.keepsake.app.ui.theme.Terracotta
import com.keepsake.app.ui.theme.WarmGray
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private val sheetCategories = listOf("general", "exam", "birthday", "anniversary", "holiday", "appointment")
private val sheetRecurrences = listOf("none", "daily", "weekly", "monthly", "yearly")
private val SheetBg = Color(0xFF141311)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventFormSheet(
    existing: EventEntity?,
    defaultDate: String,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        startDate: String,
        allDay: Boolean,
        startTime: String?,
        category: String,
        recFreq: String,
        recInterval: Int,
        recUntil: String?,
        location: String?,
        notes: String
    ) -> Unit,
    onDelete: (() -> Unit)?
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(existing, defaultDate) { mutableStateOf(existing?.title.orEmpty()) }
    var startDate by remember(existing, defaultDate) { mutableStateOf(existing?.startDate ?: defaultDate) }
    var allDay by remember(existing) { mutableStateOf((existing?.allDay ?: 1) == 1) }
    var startTime by remember(existing) { mutableStateOf(existing?.startTime ?: "09:00") }
    var category by remember(existing) { mutableStateOf(existing?.category ?: "general") }
    var recFreq by remember(existing) { mutableStateOf(existing?.recFreq ?: "none") }
    var recIntervalText by remember(existing) { mutableStateOf((existing?.recInterval ?: 1).toString()) }
    var recUntil by remember(existing) { mutableStateOf(existing?.recUntil.orEmpty()) }
    var location by remember(existing) { mutableStateOf(existing?.location.orEmpty()) }
    var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }

    var activeDatePickerTarget by remember { mutableStateOf<String?>(null) } // "start" or "until"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SheetBg,
        contentColor = Bone,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(9999.dp))
                    .background(Bone.copy(alpha = 0.22f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.72f)
                .imePadding()
                .padding(horizontal = 20.dp)
        ) {
            // Sheet Header
            Text(
                text = if (existing == null) "New Event" else "Edit Event",
                style = MaterialTheme.typography.headlineLarge,
                color = Bone,
                modifier = Modifier.padding(bottom = 14.dp)
            )

            // Scrollable Modern Form Fields
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ShadcnInputField(
                    label = "TITLE",
                    value = title,
                    onValueChange = { title = it },
                    placeholder = "e.g. Maya's Birthday"
                )

                // Hybrid Date Picker Input (type YYYY-MM-DD OR tap calendar icon)
                ShadcnInputField(
                    label = "DATE",
                    value = startDate,
                    onValueChange = { startDate = it },
                    placeholder = "YYYY-MM-DD",
                    isMono = true,
                    trailingIcon = {
                        Box(
                            modifier = Modifier
                                .pressScale(0.88f)
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Terracotta.copy(alpha = 0.16f))
                                .clickable { activeDatePickerTarget = "start" },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = "Pick start date",
                                tint = Terracotta,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                )

                // All-day / Timed Segmented Pill
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "SCHEDULE",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmGray.copy(alpha = 0.8f)
                    )
                    SegmentedPill(
                        firstLabel = "All-day",
                        secondLabel = "Timed",
                        selectedIndex = if (allDay) 0 else 1,
                        onSelect = { allDay = it == 0 }
                    )
                }

                AnimatedVisibility(visible = !allDay) {
                    ShadcnInputField(
                        label = "START TIME",
                        value = startTime,
                        onValueChange = { startTime = it },
                        placeholder = "HH:mm",
                        isMono = true
                    )
                }

                // Category Chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "CATEGORY",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmGray.copy(alpha = 0.8f)
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(sheetCategories) { cat ->
                            SheetPillOption(
                                label = cat.replaceFirstChar { it.uppercase() },
                                selected = category == cat,
                                onClick = { category = cat }
                            )
                        }
                    }
                }

                // Recurrence Chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "RECURRENCE",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmGray.copy(alpha = 0.8f)
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(sheetRecurrences) { freq ->
                            SheetPillOption(
                                label = freq.replaceFirstChar { it.uppercase() },
                                selected = recFreq == freq,
                                onClick = { recFreq = freq }
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = recFreq != "none") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(modifier = Modifier.weight(0.4f)) {
                            ShadcnInputField(
                                label = "INTERVAL",
                                value = recIntervalText,
                                onValueChange = { recIntervalText = it.filter(Char::isDigit) },
                                placeholder = "1",
                                isMono = true
                            )
                        }
                        Box(modifier = Modifier.weight(0.6f)) {
                            ShadcnInputField(
                                label = "UNTIL (OPTIONAL)",
                                value = recUntil,
                                onValueChange = { recUntil = it },
                                placeholder = "YYYY-MM-DD",
                                isMono = true,
                                trailingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .pressScale(0.88f)
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(GlassSurfaceDark)
                                            .clickable { activeDatePickerTarget = "until" },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CalendarMonth,
                                            contentDescription = "Pick end date",
                                            tint = WarmGray,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            )
                        }
                    }
                }

                ShadcnInputField(
                    label = "LOCATION",
                    value = location,
                    onValueChange = { location = it },
                    placeholder = "Optional place or hall"
                )

                ShadcnInputField(
                    label = "NOTES",
                    value = notes,
                    onValueChange = { notes = it },
                    placeholder = "Optional details...",
                    singleLine = false,
                    minLines = 2
                )

                Spacer(modifier = Modifier.height(6.dp))
            }

            // Bottom Action Row: Soft-delete icon (editing) + Full-width Save Event CTA
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onDelete != null) {
                    Box(
                        modifier = Modifier
                            .pressScale(0.92f)
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(GlassSurfaceDark)
                            .border(0.75.dp, GlassBorderDark, RoundedCornerShape(14.dp))
                            .clickable(onClick = onDelete),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete event",
                            tint = Terracotta,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .pressScale(0.97f)
                        .weight(1f)
                        .height(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Terracotta)
                        .clickable {
                            val interval = recIntervalText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                            onSave(
                                title,
                                startDate,
                                allDay,
                                if (allDay) null else startTime,
                                category,
                                recFreq,
                                interval,
                                recUntil.ifBlank { null },
                                location.ifBlank { null },
                                notes
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (existing == null) "Save Event" else "Update Event",
                        style = MaterialTheme.typography.labelLarge,
                        color = Bone
                    )
                }
            }
        }
    }

    // Modal dark terracotta DatePickerDialog for hybrid selection
    val target = activeDatePickerTarget
    if (target != null) {
        val initialMillis = remember(target, startDate, recUntil) {
            val raw = if (target == "start") startDate else recUntil
            val parsed = runCatching { LocalDate.parse(raw.trim()) }.getOrNull() ?: LocalDate.now()
            parsed.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

        DatePickerDialog(
            onDismissRequest = { activeDatePickerTarget = null },
            colors = DatePickerDefaults.colors(containerColor = SurfaceContainerHigh),
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .toString()
                            if (target == "start") startDate = picked else recUntil = picked
                        }
                        activeDatePickerTarget = null
                    }
                ) {
                    Text("Select", color = Terracotta)
                }
            },
            dismissButton = {
                TextButton(onClick = { activeDatePickerTarget = null }) {
                    Text("Cancel", color = WarmGray)
                }
            }
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = SurfaceContainerHigh,
                    titleContentColor = Bone,
                    headlineContentColor = Bone,
                    weekdayContentColor = WarmGray,
                    dayContentColor = Bone,
                    selectedDayContainerColor = Terracotta,
                    selectedDayContentColor = Bone,
                    todayDateBorderColor = Terracotta,
                    todayContentColor = Terracotta
                )
            )
        }
    }
}

@Composable
private fun ShadcnInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isMono: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    val borderColor = if (focused) Terracotta else GlassBorderDark

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (focused) Terracotta else WarmGray.copy(alpha = 0.8f)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Color.White.copy(alpha = 0.045f))
                .border(width = if (focused) 1.dp else 0.75.dp, color = borderColor, shape = shape)
                .padding(horizontal = 14.dp, vertical = if (singleLine) 12.dp else 12.dp),
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = if (isMono) MonoSmall else MaterialTheme.typography.bodyMedium,
                        color = WarmGray.copy(alpha = 0.45f)
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = singleLine,
                    minLines = minLines,
                    textStyle = (if (isMono) MonoSmall else MaterialTheme.typography.bodyMedium).copy(color = Bone),
                    cursorBrush = SolidColor(Bone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused }
                )
            }
            trailingIcon?.invoke()
        }
    }
}

@Composable
private fun SheetPillOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(9999.dp)
    Box(
        modifier = Modifier
            .pressScale(0.94f)
            .clip(shape)
            .background(if (selected) Terracotta else GlassSurfaceDark)
            .border(
                width = 0.75.dp,
                color = if (selected) Terracotta else GlassBorderDark,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) Bone else WarmGray
        )
    }
}
