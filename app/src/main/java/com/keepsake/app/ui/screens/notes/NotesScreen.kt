package com.keepsake.app.ui.screens.notes

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.keepsake.app.data.db.entities.EntryEntity
import com.keepsake.app.domain.editor.BlockStyle
import com.keepsake.app.domain.editor.RichTextCodec
import com.keepsake.app.ui.components.GlassCard
import com.keepsake.app.ui.components.SelectionActionBar
import com.keepsake.app.ui.components.editorialEnter
import com.keepsake.app.ui.components.pressScale
import com.keepsake.app.ui.screens.editor.buildRichTextPreview
import com.keepsake.app.ui.theme.Bone
import com.keepsake.app.ui.theme.CardSurface
import com.keepsake.app.ui.theme.HairlineBorder
import com.keepsake.app.ui.theme.MonoSmall
import com.keepsake.app.ui.theme.Radius
import com.keepsake.app.ui.theme.SurfaceContainerHigh
import com.keepsake.app.ui.theme.Terracotta
import com.keepsake.app.ui.theme.WarmGray
import kotlinx.coroutines.launch

@Composable
fun NotesScreen(
    @Suppress("UNUSED_PARAMETER") onSearchClick: () -> Unit,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") onCreateNote: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onOpenNote: (String) -> Unit = {},
    viewModel: NotesViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var isGridView by remember { mutableStateOf(true) } // Default: 2-column Square Grid
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val inSelectionMode = selectedIds.isNotEmpty()
    val allNotes = state.pinnedNotes + state.recentNotes

    var showSheet by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<EntryEntity?>(null) }

    BackHandler(enabled = inSelectionMode) {
        selectedIds = emptySet()
    }

    fun openNewNoteSheet() {
        editingNote = null
        showSheet = true
    }

    fun openEditNoteSheet(noteId: String) {
        scope.launch {
            editingNote = viewModel.getNoteEntity(noteId)
            showSheet = true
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                if (inSelectionMode) {
                    SelectionActionBar(
                        selectedCount = selectedIds.size,
                        allSelected = selectedIds.size == allNotes.size && allNotes.isNotEmpty(),
                        onCancel = { selectedIds = emptySet() },
                        onSelectAll = {
                            selectedIds = if (selectedIds.size == allNotes.size) {
                                emptySet()
                            } else {
                                allNotes.map { it.id }.toSet()
                            }
                        },
                        onDelete = {
                            val count = selectedIds.size
                            viewModel.deleteMany(selectedIds)
                            selectedIds = emptySet()
                            scope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                snackbarHostState.showSnackbar("Moved $count ${if (count == 1) "note" else "notes"} to Trash")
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
                            text = "Notes",
                            style = MaterialTheme.typography.displayMedium,
                            color = Bone
                        )
                        NotesViewTogglePill(
                            isGridView = isGridView,
                            onSelectGrid = { isGridView = it }
                        )
                    }
                }
            }

            if (!state.isLoading && allNotes.isEmpty()) {
                item {
                    if (isGridView) {
                        // Single square placeholder tile in the first slot of the 2-column grid
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            GlassCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .pressScale(0.985f)
                                    .clickable { openNewNoteSheet() },
                                shape = RoundedCornerShape(Radius.lg),
                                contentPadding = PaddingValues(16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Create note",
                                        tint = WarmGray.copy(alpha = 0.7f),
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text(
                                        text = "No notes yet",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Bone
                                    )
                                    Text(
                                        text = "Tap to create",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WarmGray.copy(alpha = 0.7f)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    } else {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .pressScale(0.985f)
                                .clickable { openNewNoteSheet() },
                            shape = RoundedCornerShape(Radius.lg),
                            contentPadding = PaddingValues(28.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "No notes yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Bone
                                )
                                Text(
                                    text = "Tap here or + to create a quick note.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = WarmGray
                                )
                            }
                        }
                    }
                }
            } else {
                item(key = "notes_content_switcher") {
                    AnimatedContent(
                        targetState = isGridView,
                        transitionSpec = {
                            (fadeIn(tween(180)) + scaleIn(initialScale = 0.97f, animationSpec = tween(200))) togetherWith
                                fadeOut(tween(130))
                        },
                        label = "notes_layout_toggle"
                    ) { gridMode ->
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            if (state.pinnedNotes.isNotEmpty()) {
                                Text(
                                    text = "PINNED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmGray
                                )
                                NotesCollection(
                                    notes = state.pinnedNotes,
                                    gridMode = gridMode,
                                    selectedIds = selectedIds,
                                    inSelectionMode = inSelectionMode,
                                    onNoteClick = { note ->
                                        if (inSelectionMode) {
                                            selectedIds = if (note.id in selectedIds) selectedIds - note.id else selectedIds + note.id
                                        } else {
                                            openEditNoteSheet(note.id)
                                        }
                                    },
                                    onNoteLongClick = { note ->
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        selectedIds = if (note.id in selectedIds) selectedIds - note.id else selectedIds + note.id
                                    },
                                    onTogglePin = { viewModel.togglePin(it) },
                                    onToggleChecklist = { noteId, lineIdx -> viewModel.toggleChecklistLine(noteId, lineIdx) }
                                )
                            }

                            if (state.recentNotes.isNotEmpty()) {
                                Text(
                                    text = "RECENT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmGray,
                                    modifier = Modifier.padding(top = if (state.pinnedNotes.isNotEmpty()) 8.dp else 0.dp)
                                )
                                NotesCollection(
                                    notes = state.recentNotes,
                                    gridMode = gridMode,
                                    selectedIds = selectedIds,
                                    inSelectionMode = inSelectionMode,
                                    onNoteClick = { note ->
                                        if (inSelectionMode) {
                                            selectedIds = if (note.id in selectedIds) selectedIds - note.id else selectedIds + note.id
                                        } else {
                                            openEditNoteSheet(note.id)
                                        }
                                    },
                                    onNoteLongClick = { note ->
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        selectedIds = if (note.id in selectedIds) selectedIds - note.id else selectedIds + note.id
                                    },
                                    onTogglePin = { viewModel.togglePin(it) },
                                    onToggleChecklist = { noteId, lineIdx -> viewModel.toggleChecklistLine(noteId, lineIdx) }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!inSelectionMode) {
            FloatingActionButton(
                onClick = { openNewNoteSheet() },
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
                    contentDescription = "Create quick note",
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

    if (showSheet) {
        NoteFormSheet(
            existing = editingNote,
            onDismiss = { showSheet = false },
            onSave = { title, doc, pinned ->
                viewModel.saveNote(
                    existingId = editingNote?.id,
                    title = title,
                    document = doc,
                    isPinned = pinned
                )
                showSheet = false
            },
            onDelete = editingNote?.let { note ->
                {
                    viewModel.deleteNote(note.id)
                    showSheet = false
                }
            },
            onChecklistToggled = editingNote?.let { note ->
                { lineIdx -> viewModel.toggleChecklistLine(note.id, lineIdx) }
            }
        )
    }
}

@Composable
private fun NotesCollection(
    notes: List<NoteItemUi>,
    gridMode: Boolean,
    selectedIds: Set<String>,
    inSelectionMode: Boolean,
    onNoteClick: (NoteItemUi) -> Unit,
    onNoteLongClick: (NoteItemUi) -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleChecklist: (String, Int) -> Unit
) {
    if (!gridMode) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            notes.forEach { note ->
                NoteListCard(
                    note = note,
                    isSelected = note.id in selectedIds,
                    inSelectionMode = inSelectionMode,
                    onClick = { onNoteClick(note) },
                    onLongClick = { onNoteLongClick(note) },
                    onTogglePin = { onTogglePin(note.id) },
                    onToggleChecklist = { lineIdx -> onToggleChecklist(note.id, lineIdx) }
                )
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            notes.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { note ->
                        NoteGridCard(
                            note = note,
                            isSelected = note.id in selectedIds,
                            inSelectionMode = inSelectionMode,
                            onClick = { onNoteClick(note) },
                            onLongClick = { onNoteLongClick(note) },
                            onTogglePin = { onTogglePin(note.id) },
                            onToggleChecklist = { lineIdx -> onToggleChecklist(note.id, lineIdx) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun NotesViewTogglePill(
    isGridView: Boolean,
    onSelectGrid: (Boolean) -> Unit
) {
    val pillShape = RoundedCornerShape(Radius.full)
    Row(
        modifier = Modifier
            .clip(pillShape)
            .background(CardSurface)
            .border(1.dp, HairlineBorder, pillShape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .pressScale(0.9f)
                .size(32.dp)
                .clip(CircleShape)
                .background(if (!isGridView) Terracotta else Color.Transparent)
                .clickable { onSelectGrid(false) },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                contentDescription = "List view",
                tint = if (!isGridView) Bone else WarmGray,
                modifier = Modifier.size(18.dp)
            )
        }
        Box(
            modifier = Modifier
                .pressScale(0.9f)
                .size(32.dp)
                .clip(CircleShape)
                .background(if (isGridView) Terracotta else Color.Transparent)
                .clickable { onSelectGrid(true) },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.GridView,
                contentDescription = "Grid view",
                tint = if (isGridView) Bone else WarmGray,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun InlineChecklistPreview(
    note: NoteItemUi,
    maxItems: Int,
    onToggleChecklist: (Int) -> Unit
): Boolean {
    val decodedDoc = remember(note.id, note.updatedAtUtc, note.bodyDelta) {
        RichTextCodec.decode(note.bodyDelta, note.preview)
    }
    val checklistLines = remember(decodedDoc, maxItems) {
        val split = decodedDoc.text.split('\n')
        decodedDoc.blockStyles.entries
            .filter { it.value == BlockStyle.CHECKLIST_UNCHECKED || it.value == BlockStyle.CHECKLIST_CHECKED }
            .sortedBy { it.key }
            .take(maxItems)
            .mapNotNull { (idx, style) ->
                val text = split.getOrNull(idx)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                Triple(idx, style == BlockStyle.CHECKLIST_CHECKED, text)
            }
    }
    if (checklistLines.isEmpty()) return false

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        checklistLines.forEach { (lineIdx, checked, label) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleChecklist(lineIdx) }
                    .padding(vertical = 1.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .pressScale(0.86f)
                        .size(16.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .then(
                            if (checked) {
                                Modifier.background(Terracotta)
                            } else {
                                Modifier.border(1.25.dp, Bone.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (checked) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Checked",
                            tint = Bone,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (checked) WarmGray.copy(alpha = 0.58f) else WarmGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
    return true
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NoteListCard(
    note: NoteItemUi,
    isSelected: Boolean,
    inSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleChecklist: (Int) -> Unit
) {
    val styledPreview = remember(note.id, note.updatedAtUtc, note.bodyDelta) {
        buildRichTextPreview(note.bodyDelta, note.preview)
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .editorialEnter()
            .pressScale(0.985f)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = RoundedCornerShape(Radius.lg),
        borderColor = if (isSelected) Terracotta else null,
        borderWidth = if (isSelected) 1.5.dp else 1.dp,
        containerColor = if (isSelected) Terracotta.copy(alpha = 0.08f) else Color.Transparent,
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Bone,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                NoteCardTrailingIcon(
                    isPinned = note.isPinned,
                    isSelected = isSelected,
                    inSelectionMode = inSelectionMode,
                    onTogglePin = onTogglePin
                )
            }

            Text(
                text = note.timeLabel,
                style = MonoSmall,
                color = WarmGray.copy(alpha = 0.78f),
                maxLines = 1,
                softWrap = false
            )

            val renderedChecklist = InlineChecklistPreview(
                note = note,
                maxItems = 4,
                onToggleChecklist = onToggleChecklist
            )
            if (!renderedChecklist && styledPreview.isNotEmpty()) {
                Text(
                    text = styledPreview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmGray,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NoteGridCard(
    note: NoteItemUi,
    isSelected: Boolean,
    inSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleChecklist: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val styledPreview = remember(note.id, note.updatedAtUtc, note.bodyDelta) {
        buildRichTextPreview(note.bodyDelta, note.preview)
    }

    GlassCard(
        modifier = modifier
            .aspectRatio(1f)
            .editorialEnter()
            .pressScale(0.985f)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = RoundedCornerShape(Radius.lg),
        borderColor = if (isSelected) Terracotta else null,
        borderWidth = if (isSelected) 1.5.dp else 1.dp,
        containerColor = if (isSelected) Terracotta.copy(alpha = 0.08f) else Color.Transparent,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = note.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Bone,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 4.dp)
                    )
                    NoteCardTrailingIcon(
                        isPinned = note.isPinned,
                        isSelected = isSelected,
                        inSelectionMode = inSelectionMode,
                        onTogglePin = onTogglePin
                    )
                }

                val renderedChecklist = InlineChecklistPreview(
                    note = note,
                    maxItems = 3,
                    onToggleChecklist = onToggleChecklist
                )
                if (!renderedChecklist && styledPreview.isNotEmpty()) {
                    Text(
                        text = styledPreview,
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmGray,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = note.timeLabel,
                style = MonoSmall,
                color = WarmGray.copy(alpha = 0.72f),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun NoteCardTrailingIcon(
    isPinned: Boolean,
    isSelected: Boolean,
    inSelectionMode: Boolean,
    onTogglePin: () -> Unit
) {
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
    } else {
        Icon(
            imageVector = if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
            contentDescription = if (isPinned) "Unpin note" else "Pin note",
            tint = if (isPinned) Terracotta else WarmGray.copy(alpha = 0.45f),
            modifier = Modifier
                .size(17.dp)
                .pressScale(0.85f)
                .clickable(onClick = onTogglePin)
        )
    }
}
