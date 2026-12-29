package com.keepsake.app.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.automirrored.outlined.ManageSearch
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.keepsake.app.ui.components.GlassCard
import com.keepsake.app.ui.components.pressScale
import com.keepsake.app.ui.theme.Bone
import com.keepsake.app.ui.theme.GlassBorderDark
import com.keepsake.app.ui.theme.GlassSurfaceDark
import com.keepsake.app.ui.theme.MonoSmall
import com.keepsake.app.ui.theme.SurfaceContainerHigh
import com.keepsake.app.ui.theme.Terracotta
import com.keepsake.app.ui.theme.WarmGray
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    modifier: Modifier = Modifier,
    onOpenTags: () -> Unit = {},
    onOpenPeople: () -> Unit = {},
    onOpenTrash: () -> Unit = {},
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showReminderDialog by remember { mutableStateOf(false) }
    var reminderDraft by remember { mutableStateOf(state.defaultReminderTime) }

    val themeIndex = when (state.themeMode) {
        "light" -> 1
        "system" -> 2
        else -> 0
    }
    val textScaleIndex = when (state.textScale) {
        "medium" -> 1
        "large" -> 2
        else -> 0
    }
    val weekStartIndex = if (state.weekStart == "sun") 1 else 0

    fun showToast(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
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
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Local-First Header (No avatar, no cloud sign-in)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Keepsake",
                        style = MaterialTheme.typography.displayMedium,
                        color = Bone
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = Terracotta,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Offline & Private on this device",
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmGray
                        )
                    }
                }
            }

            // Section 1: Data & Organization
            item {
                SectionGroup(title = "DATA & ORGANIZATION") {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            ProfileRowItem(
                                icon = Icons.AutoMirrored.Outlined.Label,
                                label = "Tags",
                                trailingText = state.tagCount.toString(),
                                showChevron = true,
                                onClick = onOpenTags
                            )
                            HairlineDivider()
                            ProfileRowItem(
                                icon = Icons.Outlined.Group,
                                label = "People",
                                trailingText = state.personCount.toString(),
                                showChevron = true,
                                onClick = onOpenPeople
                            )
                            HairlineDivider()
                            ProfileRowItem(
                                icon = Icons.Outlined.DeleteOutline,
                                label = "Trash (30-day retention)",
                                trailingText = state.trashCount.toString(),
                                showChevron = true,
                                onClick = onOpenTrash
                            )
                        }
                    }
                }
            }

            // Section 2: Backup & Restore
            item {
                SectionGroup(title = "BACKUP & RESTORE") {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            ProfileRowItem(
                                icon = Icons.Outlined.FolderZip,
                                iconTint = Terracotta,
                                label = "Export local .zip backup",
                                showChevron = true,
                                onClick = { showToast("Local .zip export wired in backup phase.") }
                            )
                            HairlineDivider()
                            ProfileRowItem(
                                icon = Icons.Outlined.Unarchive,
                                label = "Import .zip backup",
                                showChevron = true,
                                onClick = { showToast("Local .zip import wired in backup phase.") }
                            )
                            HairlineDivider()
                            ProfileRowItem(
                                icon = Icons.AutoMirrored.Outlined.ManageSearch,
                                label = "Rebuild search index",
                                trailingText = "FTS4",
                                showChevron = false,
                                onClick = {
                                    viewModel.rebuildSearchIndex {
                                        showToast("Search index rebuilt.")
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Section 3: Preferences
            item {
                SectionGroup(title = "PREFERENCES") {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Theme",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Bone
                                )
                                CompactOptionPill(
                                    options = listOf("Dark", "Light", "System"),
                                    selectedIndex = themeIndex,
                                    onSelect = { idx ->
                                        val value = listOf("dark", "light", "system")[idx]
                                        viewModel.setThemeMode(value)
                                        showToast("Theme saved: ${value.replaceFirstChar { it.uppercase() }}.")
                                    }
                                )
                            }
                            HairlineDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Text size",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Bone,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                CompactOptionPill(
                                    options = listOf("Small", "Medium", "Large"),
                                    selectedIndex = textScaleIndex,
                                    onSelect = { idx ->
                                        val value = listOf("small", "medium", "large")[idx]
                                        viewModel.setTextScale(value)
                                        showToast("Text size: ${value.replaceFirstChar { it.uppercase() }}")
                                    }
                                )
                            }
                            HairlineDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Week start",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Bone
                                )
                                CompactOptionPill(
                                    options = listOf("Mon", "Sun"),
                                    selectedIndex = weekStartIndex,
                                    onSelect = { idx ->
                                        val value = if (idx == 1) "sun" else "mon"
                                        viewModel.setWeekStart(value)
                                        showToast("Week start saved: ${if (idx == 1) "Sunday" else "Monday"}.")
                                    }
                                )
                            }
                            HairlineDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        reminderDraft = state.defaultReminderTime
                                        showReminderDialog = true
                                    }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Default reminder time",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Bone
                                )
                                Text(
                                    text = state.defaultReminderTime,
                                    style = MonoSmall,
                                    color = Bone
                                )
                            }
                            HairlineDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Notification permission",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Bone
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(9999.dp))
                                        .background(Terracotta.copy(alpha = 0.25f))
                                        .border(1.dp, GlassBorderDark, RoundedCornerShape(9999.dp))
                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "Allowed",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Bone
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Section 4: Security
            item {
                SectionGroup(title = "SECURITY") {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "App Lock",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Bone
                                )
                                Text(
                                    text = "Biometric / Device credential",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmGray
                                )
                            }
                            Switch(
                                checked = state.appLockEnabled,
                                onCheckedChange = {
                                    viewModel.setAppLockEnabled(it)
                                    showToast(if (it) "App Lock preference enabled." else "App Lock preference disabled.")
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Bone,
                                    checkedTrackColor = Terracotta,
                                    uncheckedThumbColor = WarmGray,
                                    uncheckedTrackColor = GlassSurfaceDark,
                                    uncheckedBorderColor = GlassBorderDark
                                )
                            )
                        }
                    }
                }
            }
        }

        if (showReminderDialog) {
            AlertDialog(
                onDismissRequest = { showReminderDialog = false },
                containerColor = SurfaceContainerHigh,
                title = { Text("Default reminder time", color = Bone) },
                text = {
                    OutlinedTextField(
                        value = reminderDraft,
                        onValueChange = { reminderDraft = it },
                        singleLine = true,
                        label = { Text("HH:mm", color = WarmGray) }
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val trimmed = reminderDraft.trim()
                            if (Regex("^([01]\\d|2[0-3]):[0-5]\\d$").matches(trimmed)) {
                                viewModel.setDefaultReminderTime(trimmed)
                                showToast("Default reminder time saved: $trimmed")
                            }
                            showReminderDialog = false
                        }
                    ) {
                        Text("Save", color = Terracotta)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showReminderDialog = false }) {
                        Text("Cancel", color = WarmGray)
                    }
                }
            )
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
}

@Composable
private fun SectionGroup(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = WarmGray,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        content()
    }
}

@Composable
private fun HairlineDivider() {
    HorizontalDivider(thickness = 1.dp, color = GlassBorderDark)
}

@Composable
private fun ProfileRowItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    iconTint: Color = WarmGray,
    trailingText: String? = null,
    showChevron: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(0.985f)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = Bone
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (trailingText != null) {
                Text(
                    text = trailingText,
                    style = MonoSmall,
                    color = WarmGray
                )
            }
            if (showChevron) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = WarmGray,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactOptionPill(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val shape = RoundedCornerShape(9999.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(GlassSurfaceDark)
            .border(1.dp, GlassBorderDark, shape)
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { index, option ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .clip(shape)
                    .background(if (selected) Terracotta else Color.Transparent)
                    .clickable { onSelect(index) }
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = option,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) Bone else WarmGray
                )
            }
        }
    }
}
