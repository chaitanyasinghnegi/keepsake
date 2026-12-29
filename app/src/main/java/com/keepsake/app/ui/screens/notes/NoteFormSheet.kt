package com.keepsake.app.ui.screens.notes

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.keepsake.app.data.db.entities.EntryEntity
import com.keepsake.app.domain.editor.BlockStyle
import com.keepsake.app.domain.editor.RichTextCodec
import com.keepsake.app.domain.editor.RichTextDocument
import com.keepsake.app.ui.components.pressScale
import com.keepsake.app.ui.theme.Bone
import com.keepsake.app.ui.theme.HairlineBorder
import com.keepsake.app.ui.theme.Radius
import com.keepsake.app.ui.theme.Terracotta
import com.keepsake.app.ui.theme.WarmGray
import kotlinx.coroutines.delay
import java.util.UUID

private val SheetSurface = Color(0xFF131211)

private data class NoteLine(
    val id: String = UUID.randomUUID().toString(),
    val field: TextFieldValue = TextFieldValue(""),
    val style: BlockStyle = BlockStyle.NORMAL
)

private fun docToLines(doc: RichTextDocument): List<NoteLine> {
    val split = if (doc.text.isEmpty()) listOf("") else doc.text.split('\n')
    return split.mapIndexed { idx, lineText ->
        NoteLine(
            field = TextFieldValue(lineText, TextRange(lineText.length)),
            style = doc.blockStyles[idx] ?: BlockStyle.NORMAL
        )
    }
}

private fun linesToDoc(lines: List<NoteLine>): RichTextDocument {
    val text = lines.joinToString("\n") { it.field.text }
    val blocks = mutableMapOf<Int, BlockStyle>()
    lines.forEachIndexed { idx, line ->
        if (line.style != BlockStyle.NORMAL) {
            blocks[idx] = line.style
        }
    }
    return RichTextDocument(text = text, inlineSpans = emptyList(), blockStyles = blocks)
}

/**
 * Modern slide-up bottom sheet for creating and editing Notes with deterministic
 * inline checkable checklists (split on Enter, exit on empty Enter / Backspace).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteFormSheet(
    existing: EntryEntity?,
    onDismiss: () -> Unit,
    onSave: (title: String, document: RichTextDocument, isPinned: Boolean) -> Unit,
    onDelete: (() -> Unit)?,
    onChecklistToggled: ((lineIndex: Int) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val titleFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    val initialDoc = remember(existing) {
        if (existing != null) RichTextCodec.decode(existing.bodyDelta, existing.bodyPlain)
        else RichTextDocument()
    }

    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var isPinned by remember(existing) { mutableStateOf((existing?.isPinned ?: 0) == 1) }
    var isDirty by remember(existing) { mutableStateOf(false) }

    var lines by remember(existing) { mutableStateOf(docToLines(initialDoc)) }
    var focusedLineIndex by remember { mutableIntStateOf(0) }
    var pendingFocusLineId by remember { mutableStateOf<String?>(null) }
    val focusRequesters = remember { mutableMapOf<String, FocusRequester>() }
    val undoStack = remember(existing) { mutableStateListOf<List<NoteLine>>() }
    val redoStack = remember(existing) { mutableStateListOf<List<NoteLine>>() }

    LaunchedEffect(existing) {
        if (existing == null) {
            delay(140L)
            runCatching {
                titleFocusRequester.requestFocus()
                keyboardController?.show()
            }
        }
    }

    // Move focus immediately to newly split/inserted checklist or paragraph line
    LaunchedEffect(pendingFocusLineId, lines) {
        val targetId = pendingFocusLineId ?: return@LaunchedEffect
        val req = focusRequesters[targetId]
        if (req != null) {
            runCatching {
                req.requestFocus()
                keyboardController?.show()
            }
            pendingFocusLineId = null
        }
    }

    fun commitLines(next: List<NoteLine>, recordUndo: Boolean = true) {
        if (recordUndo) {
            undoStack.add(lines)
            if (undoStack.size > 40) undoStack.removeAt(0)
            redoStack.clear()
        }
        lines = if (next.isEmpty()) listOf(NoteLine()) else next
        isDirty = true
    }

    fun toggleCurrentLineStyle(target: BlockStyle) {
        val idx = focusedLineIndex.coerceIn(0, lines.lastIndex)
        val current = lines[idx].style
        val nextStyle = if (current == target) BlockStyle.NORMAL else target
        val updated = lines.toMutableList()
        updated[idx] = updated[idx].copy(style = nextStyle)
        commitLines(updated)
        pendingFocusLineId = updated[idx].id
    }

    fun handleLineEnter(idx: Int) {
        val line = lines[idx]
        val isListLike = line.style == BlockStyle.BULLET_LIST ||
            line.style == BlockStyle.NUMBERED_LIST ||
            line.style == BlockStyle.CHECKLIST_UNCHECKED ||
            line.style == BlockStyle.CHECKLIST_CHECKED

        if (isListLike && line.field.text.isBlank()) {
            // Empty list/checklist line -> exit back to NORMAL WITHOUT inserting a new line or checkbox
            val updated = lines.toMutableList()
            updated[idx] = line.copy(style = BlockStyle.NORMAL)
            commitLines(updated)
            pendingFocusLineId = updated[idx].id
            return
        }

        // Split cleanly at cursor position and move trailing text onto the new line
        val text = line.field.text
        val splitAt = line.field.selection.start.coerceIn(0, text.length)
        val before = text.substring(0, splitAt)
        val after = text.substring(splitAt)

        val nextStyle = when (line.style) {
            BlockStyle.CHECKLIST_CHECKED -> BlockStyle.CHECKLIST_UNCHECKED
            BlockStyle.CHECKLIST_UNCHECKED,
            BlockStyle.BULLET_LIST,
            BlockStyle.NUMBERED_LIST -> line.style
            else -> BlockStyle.NORMAL
        }

        val newLine = NoteLine(
            field = TextFieldValue(after, TextRange(0)),
            style = nextStyle
        )
        val updated = lines.toMutableList()
        updated[idx] = line.copy(field = TextFieldValue(before, TextRange(before.length)))
        updated.add(idx + 1, newLine)
        focusedLineIndex = idx + 1
        commitLines(updated)
        pendingFocusLineId = newLine.id
    }

    fun handleLineBackspaceAtStart(idx: Int) {
        val line = lines[idx]
        if (line.style != BlockStyle.NORMAL) {
            // Backspace at index 0 of a checklist/list line converts it back to NORMAL
            val updated = lines.toMutableList()
            updated[idx] = line.copy(style = BlockStyle.NORMAL)
            commitLines(updated)
            pendingFocusLineId = updated[idx].id
        } else if (idx > 0) {
            // Merge with previous line
            val prev = lines[idx - 1]
            val mergedText = prev.field.text + line.field.text
            val mergedCursor = prev.field.text.length
            val updated = lines.toMutableList()
            updated[idx - 1] = prev.copy(field = TextFieldValue(mergedText, TextRange(mergedCursor)))
            updated.removeAt(idx)
            focusedLineIndex = idx - 1
            commitLines(updated)
            pendingFocusLineId = updated[idx - 1].id
        }
    }

    val activeStyle = lines.getOrNull(focusedLineIndex)?.style ?: BlockStyle.NORMAL

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SheetSurface,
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
                .fillMaxHeight(0.75f)
                .imePadding()
                .padding(horizontal = 20.dp)
        ) {
            // Top bar: label on left, Pin + Delete + Save (✓) on right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existing == null) "New Note" else "Edit Note",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmGray
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SheetIconBtn(
                        icon = if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                        contentDescription = "Pin note",
                        tint = if (isPinned) Terracotta else WarmGray,
                        onClick = {
                            isPinned = !isPinned
                            isDirty = true
                        }
                    )
                    if (onDelete != null) {
                        SheetIconBtn(
                            icon = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete note",
                            tint = Terracotta,
                            onClick = onDelete
                        )
                    }
                    Box(
                        modifier = Modifier
                            .pressScale(0.9f)
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (isDirty) Terracotta else Color(0xFF1E1C19))
                            .border(
                                width = 1.dp,
                                color = if (isDirty) Terracotta else HairlineBorder,
                                shape = CircleShape
                            )
                            .clickable {
                                onSave(title, linesToDoc(lines), isPinned)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Save note",
                            tint = Bone,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Seamless Title + Inline Content Flow
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (title.isEmpty()) {
                        Text(
                            text = "Note title",
                            style = MaterialTheme.typography.headlineLarge,
                            color = WarmGray.copy(alpha = 0.42f)
                        )
                    }
                    BasicTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            isDirty = true
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.headlineLarge.copy(color = Bone),
                        cursorBrush = SolidColor(Bone),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(
                            onNext = {
                                val firstId = lines.firstOrNull()?.id
                                if (firstId != null) pendingFocusLineId = firstId
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(titleFocusRequester)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Deterministic line-by-line flow with inline tappable checkboxes
                var numberedCounter = 0
                lines.forEachIndexed { idx, line ->
                    val displayNumber = if (line.style == BlockStyle.NUMBERED_LIST) {
                        numberedCounter += 1
                        numberedCounter
                    } else {
                        numberedCounter = 0
                        0
                    }

                    val requester = focusRequesters.getOrPut(line.id) { FocusRequester() }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        when (line.style) {
                            BlockStyle.CHECKLIST_UNCHECKED, BlockStyle.CHECKLIST_CHECKED -> {
                                val checked = line.style == BlockStyle.CHECKLIST_CHECKED
                                Box(
                                    modifier = Modifier
                                        .padding(top = 3.dp)
                                        .pressScale(0.86f)
                                        .size(20.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .then(
                                            if (checked) {
                                                Modifier.background(Terracotta)
                                            } else {
                                                Modifier.border(1.5.dp, Bone.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                            }
                                        )
                                        .clickable {
                                            val updated = lines.toMutableList()
                                            updated[idx] = line.copy(
                                                style = if (checked) BlockStyle.CHECKLIST_UNCHECKED else BlockStyle.CHECKLIST_CHECKED
                                            )
                                            commitLines(updated)
                                            onChecklistToggled?.invoke(idx)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (checked) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Checked",
                                            tint = Bone,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                            BlockStyle.BULLET_LIST -> {
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Terracotta,
                                    modifier = Modifier.padding(start = 4.dp, end = 2.dp)
                                )
                            }
                            BlockStyle.NUMBERED_LIST -> {
                                Text(
                                    text = "$displayNumber.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Terracotta,
                                    modifier = Modifier.padding(start = 2.dp)
                                )
                            }
                            else -> Unit
                        }

                        val isChecked = line.style == BlockStyle.CHECKLIST_CHECKED
                        Box(modifier = Modifier.weight(1f)) {
                            if (line.field.text.isEmpty() && idx == 0 && line.style == BlockStyle.NORMAL) {
                                Text(
                                    text = "Start writing or add a checklist...",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = WarmGray.copy(alpha = 0.4f)
                                )
                            }
                            BasicTextField(
                                value = line.field,
                                onValueChange = { incoming ->
                                    if (incoming.text.contains('\n')) {
                                        val clean = incoming.text.replace("\n", "")
                                        val cursor = incoming.selection.start.coerceIn(0, clean.length)
                                        val updated = lines.toMutableList()
                                        updated[idx] = line.copy(
                                            field = TextFieldValue(clean, TextRange(cursor))
                                        )
                                        lines = updated
                                        handleLineEnter(idx)
                                    } else {
                                        val updated = lines.toMutableList()
                                        updated[idx] = line.copy(field = incoming)
                                        if (incoming.text != line.field.text) {
                                            commitLines(updated)
                                        } else {
                                            lines = updated
                                        }
                                    }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(
                                    onNext = { handleLineEnter(idx) }
                                ),
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = if (isChecked) WarmGray.copy(alpha = 0.6f) else Bone,
                                    textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                cursorBrush = SolidColor(Bone),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(requester)
                                    .onFocusChanged { if (it.isFocused) focusedLineIndex = idx }
                                    .onPreviewKeyEvent { keyEvent ->
                                        if (keyEvent.type == KeyEventType.KeyDown &&
                                            keyEvent.key == Key.Backspace &&
                                            line.field.selection.collapsed &&
                                            line.field.selection.start == 0
                                        ) {
                                            handleLineBackspaceAtStart(idx)
                                            true
                                        } else {
                                            false
                                        }
                                    }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            // Minimal centered formatting pill (Bullet, Numbered, Checklist, Undo, Redo)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(Radius.full))
                        .background(Color(0xFF1A1917))
                        .border(1.dp, HairlineBorder, RoundedCornerShape(Radius.full))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SheetFormatBtn(
                        icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                        contentDescription = "Bullet list",
                        active = activeStyle == BlockStyle.BULLET_LIST,
                        onClick = { toggleCurrentLineStyle(BlockStyle.BULLET_LIST) }
                    )
                    SheetFormatBtn(
                        icon = Icons.Rounded.FormatListNumbered,
                        contentDescription = "Numbered list",
                        active = activeStyle == BlockStyle.NUMBERED_LIST,
                        onClick = { toggleCurrentLineStyle(BlockStyle.NUMBERED_LIST) }
                    )
                    SheetFormatBtn(
                        icon = Icons.Rounded.Checklist,
                        contentDescription = "Checklist",
                        active = activeStyle == BlockStyle.CHECKLIST_UNCHECKED || activeStyle == BlockStyle.CHECKLIST_CHECKED,
                        onClick = { toggleCurrentLineStyle(BlockStyle.CHECKLIST_UNCHECKED) }
                    )
                    SheetFormatBtn(
                        icon = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Undo",
                        active = undoStack.isNotEmpty(),
                        onClick = {
                            if (undoStack.isNotEmpty()) {
                                redoStack.add(lines)
                                val prev = undoStack.removeAt(undoStack.lastIndex)
                                commitLines(prev, recordUndo = false)
                            }
                        }
                    )
                    SheetFormatBtn(
                        icon = Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = "Redo",
                        active = redoStack.isNotEmpty(),
                        onClick = {
                            if (redoStack.isNotEmpty()) {
                                undoStack.add(lines)
                                val next = redoStack.removeAt(redoStack.lastIndex)
                                commitLines(next, recordUndo = false)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetIconBtn(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .pressScale(0.9f)
            .size(36.dp)
            .clip(CircleShape)
            .background(Color(0xFF1E1C19))
            .border(1.dp, HairlineBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SheetFormatBtn(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .pressScale(0.88f)
            .size(36.dp)
            .clip(CircleShape)
            .background(if (active) Terracotta.copy(alpha = 0.25f) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) Bone else WarmGray,
            modifier = Modifier.size(18.dp)
        )
    }
}
