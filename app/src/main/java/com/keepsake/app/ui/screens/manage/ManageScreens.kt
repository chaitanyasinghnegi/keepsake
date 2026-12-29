package com.keepsake.app.ui.screens.manage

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.keepsake.app.ui.components.GlassCard
import com.keepsake.app.ui.components.editorialEnter
import com.keepsake.app.ui.components.pressScale
import com.keepsake.app.ui.theme.Bone
import com.keepsake.app.ui.theme.GlassBorderDark
import com.keepsake.app.ui.theme.GlassSurfaceDark
import com.keepsake.app.ui.theme.MonoSmall
import com.keepsake.app.ui.theme.SurfaceContainerHigh
import com.keepsake.app.ui.theme.Terracotta
import com.keepsake.app.ui.theme.WarmGray

@Composable
fun NamedEntityManageScreen(
    title: String,
    emptyMessage: String,
    prefix: String,
    onBack: () -> Unit,
    isPeople: Boolean,
    viewModel: ManageViewModel = hiltViewModel()
) {
    val items by if (isPeople) {
        viewModel.people.collectAsStateWithLifecycle()
    } else {
        viewModel.tags.collectAsStateWithLifecycle()
    }

    var renameTarget by remember { mutableStateOf<NamedCountItemUi?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<NamedCountItemUi?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        ManageTopBar(title = title, onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (items.isEmpty()) {
                item {
                    EmptyManageCard(message = emptyMessage)
                }
            } else {
                items(items, key = { it.id }) { item ->
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .editorialEnter(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$prefix${item.name}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Bone
                                )
                                Text(
                                    text = "${item.count} ${if (item.count == 1) "item" else "items"}",
                                    style = MonoSmall,
                                    color = WarmGray
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Rename",
                                    tint = Bone,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable {
                                            renameInput = item.name
                                            renameTarget = item
                                        }
                                )
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete",
                                    tint = Terracotta,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable { deleteTarget = item }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = SurfaceContainerHigh,
            title = { Text("Rename", color = Bone) },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (isPeople) viewModel.renamePerson(target.id, renameInput)
                        else viewModel.renameTag(target.id, renameInput)
                        renameTarget = null
                    }
                ) {
                    Text("Save", color = Terracotta)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text("Cancel", color = WarmGray)
                }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = SurfaceContainerHigh,
            title = { Text("Delete \"$prefix${target.name}\"?", color = Bone) },
            text = {
                Text(
                    "It will be removed from ${target.count} linked ${if (target.count == 1) "item" else "items"}.",
                    color = WarmGray
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (isPeople) viewModel.deletePerson(target.id)
                        else viewModel.deleteTag(target.id)
                        deleteTarget = null
                    }
                ) {
                    Text("Delete", color = Terracotta)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("Cancel", color = WarmGray)
                }
            }
        )
    }
}

@Composable
fun TrashManageScreen(
    onBack: () -> Unit,
    viewModel: ManageViewModel = hiltViewModel()
) {
    val items by viewModel.trashItems.collectAsStateWithLifecycle()
    var confirmEmpty by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        ManageTopBar(
            title = "Trash",
            onBack = onBack,
            trailingActionLabel = if (items.isNotEmpty()) "Empty" else null,
            onTrailingAction = { confirmEmpty = true }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (items.isEmpty()) {
                item {
                    EmptyManageCard(message = "Trash is empty. Soft-deleted entries and events stay here for 30 days.")
                }
            } else {
                items(items, key = { "${it.isEvent}_${it.id}" }) { item ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Bone
                                )
                                Text(
                                    text = "${item.kindLabel} · ${item.daysRemaining}d left",
                                    style = MonoSmall,
                                    color = WarmGray
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Icon(
                                    imageVector = Icons.Outlined.RestoreFromTrash,
                                    contentDescription = "Restore",
                                    tint = Bone,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clickable { viewModel.restoreTrashItem(item) }
                                )
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete forever",
                                    tint = Terracotta,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clickable { viewModel.deleteForever(item) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmEmpty) {
        AlertDialog(
            onDismissRequest = { confirmEmpty = false },
            containerColor = SurfaceContainerHigh,
            title = { Text("Empty Trash?", color = Bone) },
            text = {
                Text(
                    "All ${items.size} items in Trash will be permanently deleted.",
                    color = WarmGray
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.emptyTrash()
                        confirmEmpty = false
                    }
                ) {
                    Text("Empty", color = Terracotta)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmEmpty = false }) {
                    Text("Cancel", color = WarmGray)
                }
            }
        )
    }
}

@Composable
private fun ManageTopBar(
    title: String,
    onBack: () -> Unit,
    trailingActionLabel: String? = null,
    onTrailingAction: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .pressScale(0.9f)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(GlassSurfaceDark)
                    .border(1.dp, GlassBorderDark, CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = Bone,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = Bone
            )
        }

        if (trailingActionLabel != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(9999.dp))
                    .background(Terracotta.copy(alpha = 0.25f))
                    .border(1.dp, GlassBorderDark, RoundedCornerShape(9999.dp))
                    .clickable(onClick = onTrailingAction)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = trailingActionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = Bone
                )
            }
        }
    }
}

@Composable
private fun EmptyManageCard(message: String) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(28.dp)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = WarmGray,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
