package com.keepsake.app.ui.screens.focus

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.keepsake.app.data.db.entities.HabitEntity
import com.keepsake.app.ui.components.pressScale
import com.keepsake.app.ui.theme.Bone
import com.keepsake.app.ui.theme.HairlineBorder
import com.keepsake.app.ui.theme.MonoSmall
import com.keepsake.app.ui.theme.Radius
import com.keepsake.app.ui.theme.Terracotta
import com.keepsake.app.ui.theme.WarmGray

private val HabitSheetBg = Color(0xFF131211)
private val frequencies = listOf("daily" to "Daily", "weekly" to "Weekly", "monthly" to "Monthly")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitFormSheet(
    existing: HabitEntity?,
    onDismiss: () -> Unit,
    onSave: (title: String, frequencyType: String, targetCount: Int, scheduleDay: Int?) -> Unit,
    onDelete: (() -> Unit)?
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var frequencyType by remember(existing) {
        mutableStateOf(
            when (existing?.frequencyType) {
                "weekly", "monthly" -> existing.frequencyType
                else -> "daily"
            }
        )
    }
    var targetCount by remember(existing) { mutableIntStateOf(existing?.targetCount ?: 1) }
    var titleFocused by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = HabitSheetBg,
        contentColor = Bone,
        shape = RoundedCornerShape(topStart = Radius.xl, topEnd = Radius.xl),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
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
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = if (existing == null) "New Habit" else "Edit Habit",
                style = MaterialTheme.typography.headlineLarge,
                color = Bone
            )

            // Title Input
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "HABIT",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (titleFocused) Terracotta else WarmGray.copy(alpha = 0.8f)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Radius.md))
                        .background(Color.White.copy(alpha = 0.045f))
                        .border(
                            width = if (titleFocused) 1.dp else 1.dp,
                            color = if (titleFocused) Terracotta else HairlineBorder,
                            shape = RoundedCornerShape(Radius.md)
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    if (title.isEmpty()) {
                        Text(
                            text = "e.g. Drink water, Shower, Water plants",
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmGray.copy(alpha = 0.45f)
                        )
                    }
                    BasicTextField(
                        value = title,
                        onValueChange = { title = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = Bone),
                        cursorBrush = SolidColor(Bone),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { titleFocused = it.isFocused }
                    )
                }
            }

            // Frequency selector pill (Daily | Alternate | Weekly)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "CADENCE",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmGray.copy(alpha = 0.8f)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Radius.full))
                        .background(Color(0xFF1A1917))
                        .border(1.dp, HairlineBorder, RoundedCornerShape(Radius.full))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    frequencies.forEach { (key, label) ->
                        val selected = frequencyType == key
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .pressScale(0.95f)
                                .clip(RoundedCornerShape(Radius.full))
                                .background(if (selected) Terracotta else Color.Transparent)
                                .clickable { frequencyType = key }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) Bone else WarmGray,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Target count stepper (1x binary -> up to 20x counter)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radius.md))
                    .background(Color(0xFF1A1917))
                    .border(1.dp, HairlineBorder, RoundedCornerShape(Radius.md))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Daily target",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Bone
                    )
                    Text(
                        text = if (targetCount == 1) "Simple check-off" else "$targetCount times per due day",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmGray
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .pressScale(0.88f)
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF252320))
                            .clickable { if (targetCount > 1) targetCount -= 1 },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease target", tint = Bone, modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = "${targetCount}×",
                        style = MonoSmall,
                        color = Bone
                    )
                    Box(
                        modifier = Modifier
                            .pressScale(0.88f)
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF252320))
                            .clickable { if (targetCount < 20) targetCount += 1 },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase target", tint = Bone, modifier = Modifier.size(16.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Action row: Delete (when editing) + Save Habit button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onDelete != null) {
                    Box(
                        modifier = Modifier
                            .pressScale(0.92f)
                            .size(48.dp)
                            .clip(RoundedCornerShape(Radius.md))
                            .background(Color(0xFF1E1C19))
                            .border(1.dp, HairlineBorder, RoundedCornerShape(Radius.md))
                            .clickable(onClick = onDelete),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete habit",
                            tint = Terracotta,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .pressScale(0.97f)
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(Radius.md))
                        .background(Terracotta)
                        .clickable {
                            onSave(title, frequencyType, targetCount, existing?.scheduleDay)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (existing == null) "Save Habit" else "Update Habit",
                        style = MaterialTheme.typography.labelLarge,
                        color = Bone
                    )
                }
            }
        }
    }
}
