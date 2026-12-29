package com.keepsake.app.ui.screens.editor

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.FormatStrikethrough
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.keepsake.app.domain.editor.BlockStyle
import com.keepsake.app.domain.editor.InlineStyle
import com.keepsake.app.domain.editor.RichTextDocument
import com.keepsake.app.domain.editor.RichTextEngine
import com.keepsake.app.ui.components.GlassCard
import com.keepsake.app.ui.components.pressScale
import com.keepsake.app.ui.theme.Bone
import com.keepsake.app.ui.theme.GlassBorderDark
import com.keepsake.app.ui.theme.GlassSurfaceDark
import com.keepsake.app.ui.theme.MonoSmall
import com.keepsake.app.ui.theme.SurfaceContainerHigh
import com.keepsake.app.ui.theme.Terracotta
import com.keepsake.app.ui.theme.WarmGray
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class MetaDialogMode { Tag, Person, Location }
private data class EditorSnapshot(val doc: RichTextDocument, val field: TextFieldValue)

@Composable
fun EntryEditorScreen(
    entryId: String?,
    entryKind: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EntryEditorViewModel = hiltViewModel()
) {
    LaunchedEffect(entryId, entryKind) {
        viewModel.load(entryId, entryKind)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val titleFocusRequester = remember { FocusRequester() }
    val bodyFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    var menuExpanded by remember { mutableStateOf(false) }
    var showUnsavedDialog by remember { mutableStateOf(false) }
    var showAttachmentsStrip by remember { mutableStateOf(false) }
    var attachmentCount by remember(entryId) { mutableIntStateOf(0) }
    var activeDialog by remember { mutableStateOf<MetaDialogMode?>(null) }
    var dialogInput by remember { mutableStateOf("") }
    var savePulse by remember { mutableStateOf(false) }

    // Live WYSIWYG rich-text state + full undo/redo snapshots
    var localDoc by remember(entryId) { mutableStateOf(RichTextDocument()) }
    var bodyFieldValue by remember(entryId) { mutableStateOf(TextFieldValue("")) }
    var activeInlineStyles by remember(entryId) { mutableStateOf<Set<InlineStyle>>(emptySet()) }
    var syncedFromVm by remember(entryId) { mutableStateOf(false) }
    val undoStack = remember(entryId) { mutableStateListOf<EditorSnapshot>() }
    val redoStack = remember(entryId) { mutableStateListOf<EditorSnapshot>() }

    LaunchedEffect(state.isInitialized) {
        if (state.isInitialized && !syncedFromVm) {
            localDoc = state.document
            bodyFieldValue = TextFieldValue(
                text = state.document.text,
                selection = TextRange(state.document.text.length)
            )
            activeInlineStyles = RichTextEngine.stylesAtCursor(localDoc, bodyFieldValue.selection.start)
            syncedFromVm = true
            if (state.isNew) {
                delay(120L)
                runCatching {
                    titleFocusRequester.requestFocus()
                    keyboardController?.show()
                }
            }
        }
    }

    val activeBlockStyle = RichTextEngine.blockStyleAtCursor(localDoc, bodyFieldValue.selection.start)

    fun commitDocChange(newDoc: RichTextDocument, newField: TextFieldValue) {
        undoStack.add(EditorSnapshot(localDoc, bodyFieldValue))
        if (undoStack.size > 40) undoStack.removeAt(0)
        redoStack.clear()
        localDoc = newDoc
        bodyFieldValue = newField
        viewModel.onDocumentChange(newDoc)
    }

    fun onBodyValueChange(incoming: TextFieldValue) {
        if (incoming.text == localDoc.text) {
            // Pure cursor/selection move — sync active inline style toggles with cursor position
            bodyFieldValue = incoming
            if (incoming.selection.collapsed) {
                activeInlineStyles = RichTextEngine.stylesAtCursor(localDoc, incoming.selection.start)
            }
        } else {
            val updatedDoc = RichTextEngine.applyEdit(
                doc = localDoc,
                newText = incoming.text,
                activeInlineStyles = activeInlineStyles
            )
            commitDocChange(updatedDoc, incoming)
        }
    }

    fun handleInlineStyleToggle(style: InlineStyle) {
        val sel = bodyFieldValue.selection
        if (sel.collapsed) {
            // Toggle style for upcoming typed characters
            activeInlineStyles = if (style in activeInlineStyles) {
                activeInlineStyles - style
            } else {
                activeInlineStyles + style
            }
        } else {
            // Apply/remove span immediately across the selected range
            val updatedDoc = RichTextEngine.toggleInlineStyle(localDoc, sel.start, sel.end, style)
            commitDocChange(updatedDoc, bodyFieldValue)
            activeInlineStyles = if (style in activeInlineStyles) {
                activeInlineStyles - style
            } else {
                activeInlineStyles + style
            }
        }
    }

    fun handleBlockStyleToggle(style: BlockStyle) {
        val updatedDoc = RichTextEngine.toggleBlockStyle(localDoc, bodyFieldValue.selection.start, style)
        commitDocChange(updatedDoc, bodyFieldValue)
    }

    fun triggerSave(exitAfter: Boolean = false) {
        viewModel.save {
            savePulse = true
            scope.launch {
                if (exitAfter) {
                    onBack()
                } else {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar("Saved")
                    delay(280L)
                    savePulse = false
                }
            }
        }
    }

    val handleBack: () -> Unit = {
        val emptyDraft = state.title.isBlank() && localDoc.text.isBlank()
        when {
            emptyDraft -> viewModel.discardAndClose(onDone = onBack)
            state.isDirty -> showUnsavedDialog = true
            else -> onBack()
        }
    }

    BackHandler(onBack = handleBack)

    val checkScale by animateFloatAsState(
        targetValue = if (savePulse) 1.18f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
        label = "save_check_pulse"
    )

    val displayDate = state.localDate?.let {
        runCatching {
            LocalDate.parse(it).format(DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH))
        }.getOrNull()
    } ?: "No date"

    val visualTransformation = remember(localDoc) {
        RichTextVisualTransformation(localDoc)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Minimal Distraction-Free Top Bar with Explicit Save Checkmark (✓)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                EditorTopIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = handleBack
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EditorTopIconButton(
                        icon = if (state.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Favorite entry",
                        tint = if (state.isFavorite) Terracotta else WarmGray,
                        onClick = { viewModel.toggleFavorite() }
                    )

                    Box {
                        EditorTopIconButton(
                            icon = Icons.Rounded.MoreVert,
                            contentDescription = "More options",
                            onClick = { menuExpanded = true }
                        )
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            modifier = Modifier.background(SurfaceContainerHigh)
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (state.isPinned) "Unpin" else "Pin",
                                        color = Bone
                                    )
                                },
                                onClick = {
                                    viewModel.togglePinned()
                                    menuExpanded = false
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Delete to Trash",
                                        color = Terracotta
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    viewModel.deleteToTrash(onDone = onBack)
                                }
                            )
                        }
                    }

                    // Explicit Save checkmark button (terracotta when dirty, glass when clean)
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = checkScale
                                scaleY = checkScale
                            }
                            .pressScale(0.88f)
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (state.isDirty) Terracotta else GlassSurfaceDark)
                            .border(
                                width = 0.75.dp,
                                color = if (state.isDirty) Terracotta else GlassBorderDark,
                                shape = CircleShape
                            )
                            .clickable { triggerSave(exitAfter = true) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Save entry",
                            tint = Bone,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Scrollable Zen StoryPad Canvas
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 148.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Compact Glass Metadata Pills Row ABOVE Title (Stories only — hidden for Notes)
                if (state.kind != "note") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 4.dp)
                    ) {
                        item {
                            EditorMetaPill(
                                icon = Icons.Outlined.CalendarToday,
                                label = displayDate,
                                isMono = true,
                                textColor = Bone,
                                onClick = {}
                            )
                        }
                        item {
                            EditorMetaPill(
                                icon = Icons.Outlined.Schedule,
                                label = state.localTime ?: "--:--",
                                isMono = true,
                                textColor = Bone,
                                onClick = {}
                            )
                        }
                        items(state.tags, key = { "tag_${it.id}" }) { tag ->
                            RemovableMetaPill(
                                label = "#${tag.name}",
                                onRemove = { viewModel.removeTag(tag.id) }
                            )
                        }
                        item {
                            EditorMetaPill(
                                icon = Icons.AutoMirrored.Outlined.Label,
                                label = "Tag +",
                                onClick = {
                                    dialogInput = ""
                                    activeDialog = MetaDialogMode.Tag
                                }
                            )
                        }
                        items(state.people, key = { "person_${it.id}" }) { person ->
                            RemovableMetaPill(
                                label = person.name,
                                onRemove = { viewModel.removePerson(person.id) }
                            )
                        }
                        item {
                            EditorMetaPill(
                                icon = Icons.Outlined.PersonAdd,
                                label = "Person +",
                                onClick = {
                                    dialogInput = ""
                                    activeDialog = MetaDialogMode.Person
                                }
                            )
                        }
                        item {
                            EditorMetaPill(
                                icon = Icons.Outlined.LocationOn,
                                label = state.location.ifBlank { "Location" },
                                textColor = if (state.location.isNotBlank()) Bone else WarmGray,
                                onClick = {
                                    dialogInput = state.location
                                    activeDialog = MetaDialogMode.Location
                                }
                            )
                        }
                    }
                }

                // Seamless flush Title + Body canvas (zero divider, zero box gap)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (state.title.isEmpty()) {
                            Text(
                                text = if (state.kind == "note") "Untitled note..." else "Untitled story...",
                                style = MaterialTheme.typography.headlineLarge,
                                color = WarmGray.copy(alpha = 0.45f)
                            )
                        }
                        BasicTextField(
                            value = state.title,
                            onValueChange = { viewModel.onTitleChange(it) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.headlineLarge.copy(color = Bone),
                            cursorBrush = SolidColor(Bone),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(
                                onNext = {
                                    runCatching { bodyFocusRequester.requestFocus() }
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(titleFocusRequester)
                        )
                    }

                    // Live WYSIWYG Body Editor Canvas flowing seamlessly right below Title
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (bodyFieldValue.text.isEmpty() && activeBlockStyle == BlockStyle.NORMAL) {
                            Text(
                                text = "Write quietly — everything stays offline on this device...",
                                style = MaterialTheme.typography.bodyLarge,
                                color = WarmGray.copy(alpha = 0.42f)
                            )
                        }
                        BasicTextField(
                            value = bodyFieldValue,
                            onValueChange = { onBodyValueChange(it) },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = Bone),
                            cursorBrush = SolidColor(Bone),
                            visualTransformation = visualTransformation,
                            minLines = 12,
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(bodyFocusRequester)
                        )
                    }
                }

                // Real interactive checkboxes for checklist lines (tappable 22dp hitbox)
                val checklistLines = remember(localDoc) {
                    val split = localDoc.text.split('\n')
                    localDoc.blockStyles.entries
                        .filter { it.value == BlockStyle.CHECKLIST_UNCHECKED || it.value == BlockStyle.CHECKLIST_CHECKED }
                        .sortedBy { it.key }
                        .mapNotNull { (idx, style) ->
                            val lineText = split.getOrNull(idx)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                            Triple(idx, style == BlockStyle.CHECKLIST_CHECKED, lineText)
                        }
                }
                if (checklistLines.isNotEmpty()) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "CHECKLIST",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmGray
                            )
                            checklistLines.forEach { (lineIdx, checked, label) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val toggled = RichTextEngine.toggleChecklistLine(localDoc, lineIdx)
                                            commitDocChange(toggled, bodyFieldValue)
                                        }
                                        .padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .pressScale(0.86f)
                                            .size(22.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .then(
                                                if (checked) {
                                                    Modifier.background(Terracotta)
                                                } else {
                                                    Modifier.border(1.5.dp, Bone.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (checked) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Checked",
                                                tint = Bone,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            textDecoration = if (checked) androidx.compose.ui.text.style.TextDecoration.LineThrough else androidx.compose.ui.text.style.TextDecoration.None
                                        ),
                                        color = if (checked) WarmGray.copy(alpha = 0.65f) else Bone,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        // Bottom Docked Column: Expandable Attachment Strip + Live Formatting Toolbar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnimatedVisibility(
                visible = showAttachmentsStrip,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "ATTACHMENTS ($attachmentCount/10)",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmGray
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            itemsIndexed(List(attachmentCount) { it }) { idx, _ ->
                                AttachmentPlaceholderTile(variant = idx)
                            }
                            if (attachmentCount < 10) {
                                item {
                                    AddAttachmentTile(
                                        onClick = {
                                            if (attachmentCount < 10) attachmentCount += 1
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Compact Floating Frosted-Glass Live Formatting Toolbar
            // Notes get a simplified pill (Bullet, Numbered, Checklist, Undo, Redo); Stories keep the full toolbar.
            if (state.kind == "note") {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    GlassCard(
                        shape = RoundedCornerShape(9999.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FormatIconButton(
                                icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                                contentDescription = "Bullet list",
                                active = activeBlockStyle == BlockStyle.BULLET_LIST,
                                onClick = { handleBlockStyleToggle(BlockStyle.BULLET_LIST) }
                            )
                            FormatIconButton(
                                icon = Icons.Rounded.FormatListNumbered,
                                contentDescription = "Numbered list",
                                active = activeBlockStyle == BlockStyle.NUMBERED_LIST,
                                onClick = { handleBlockStyleToggle(BlockStyle.NUMBERED_LIST) }
                            )
                            FormatIconButton(
                                icon = Icons.Rounded.Checklist,
                                contentDescription = "Checklist",
                                active = activeBlockStyle == BlockStyle.CHECKLIST_UNCHECKED ||
                                    activeBlockStyle == BlockStyle.CHECKLIST_CHECKED,
                                onClick = {
                                    val nextStyle = when (activeBlockStyle) {
                                        BlockStyle.CHECKLIST_UNCHECKED -> BlockStyle.CHECKLIST_CHECKED
                                        BlockStyle.CHECKLIST_CHECKED -> BlockStyle.NORMAL
                                        else -> BlockStyle.CHECKLIST_UNCHECKED
                                    }
                                    handleBlockStyleToggle(nextStyle)
                                }
                            )
                            FormatIconButton(
                                icon = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = "Undo",
                                active = undoStack.isNotEmpty(),
                                onClick = {
                                    if (undoStack.isNotEmpty()) {
                                        redoStack.add(EditorSnapshot(localDoc, bodyFieldValue))
                                        val prev = undoStack.removeAt(undoStack.lastIndex)
                                        localDoc = prev.doc
                                        bodyFieldValue = prev.field
                                        activeInlineStyles = RichTextEngine.stylesAtCursor(localDoc, bodyFieldValue.selection.start)
                                        viewModel.onDocumentChange(localDoc)
                                    }
                                }
                            )
                            FormatIconButton(
                                icon = Icons.AutoMirrored.Rounded.Redo,
                                contentDescription = "Redo",
                                active = redoStack.isNotEmpty(),
                                onClick = {
                                    if (redoStack.isNotEmpty()) {
                                        undoStack.add(EditorSnapshot(localDoc, bodyFieldValue))
                                        val next = redoStack.removeAt(redoStack.lastIndex)
                                        localDoc = next.doc
                                        bodyFieldValue = next.field
                                        activeInlineStyles = RichTextEngine.stylesAtCursor(localDoc, bodyFieldValue.selection.start)
                                        viewModel.onDocumentChange(localDoc)
                                    }
                                }
                            )
                        }
                    }
                }
            } else {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(9999.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            FormatIconButton(
                                icon = Icons.Rounded.FormatBold,
                                contentDescription = "Bold",
                                active = InlineStyle.BOLD in activeInlineStyles,
                                onClick = { handleInlineStyleToggle(InlineStyle.BOLD) }
                            )
                        }
                        item {
                            FormatIconButton(
                                icon = Icons.Rounded.FormatItalic,
                                contentDescription = "Italic",
                                active = InlineStyle.ITALIC in activeInlineStyles,
                                onClick = { handleInlineStyleToggle(InlineStyle.ITALIC) }
                            )
                        }
                        item {
                            FormatIconButton(
                                icon = Icons.Rounded.FormatUnderlined,
                                contentDescription = "Underline",
                                active = InlineStyle.UNDERLINE in activeInlineStyles,
                                onClick = { handleInlineStyleToggle(InlineStyle.UNDERLINE) }
                            )
                        }
                        item {
                            FormatIconButton(
                                icon = Icons.Rounded.FormatStrikethrough,
                                contentDescription = "Strikethrough",
                                active = InlineStyle.STRIKETHROUGH in activeInlineStyles,
                                onClick = { handleInlineStyleToggle(InlineStyle.STRIKETHROUGH) }
                            )
                        }
                        item {
                            FormatIconButton(
                                icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                                contentDescription = "Bullet list",
                                active = activeBlockStyle == BlockStyle.BULLET_LIST,
                                onClick = { handleBlockStyleToggle(BlockStyle.BULLET_LIST) }
                            )
                        }
                        item {
                            FormatIconButton(
                                icon = Icons.Rounded.FormatListNumbered,
                                contentDescription = "Numbered list",
                                active = activeBlockStyle == BlockStyle.NUMBERED_LIST,
                                onClick = { handleBlockStyleToggle(BlockStyle.NUMBERED_LIST) }
                            )
                        }
                        item {
                            FormatIconButton(
                                icon = Icons.Rounded.FormatQuote,
                                contentDescription = "Blockquote",
                                active = activeBlockStyle == BlockStyle.BLOCKQUOTE,
                                onClick = { handleBlockStyleToggle(BlockStyle.BLOCKQUOTE) }
                            )
                        }
                        item {
                            FormatIconButton(
                                icon = Icons.Outlined.AttachFile,
                                contentDescription = "Attachments",
                                active = showAttachmentsStrip,
                                onClick = { showAttachmentsStrip = !showAttachmentsStrip }
                            )
                        }
                        item {
                            FormatIconButton(
                                icon = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = "Undo",
                                active = undoStack.isNotEmpty(),
                                onClick = {
                                    if (undoStack.isNotEmpty()) {
                                        redoStack.add(EditorSnapshot(localDoc, bodyFieldValue))
                                        val prev = undoStack.removeAt(undoStack.lastIndex)
                                        localDoc = prev.doc
                                        bodyFieldValue = prev.field
                                        activeInlineStyles = RichTextEngine.stylesAtCursor(localDoc, bodyFieldValue.selection.start)
                                        viewModel.onDocumentChange(localDoc)
                                    }
                                }
                            )
                        }
                        item {
                            FormatIconButton(
                                icon = Icons.AutoMirrored.Rounded.Redo,
                                contentDescription = "Redo",
                                active = redoStack.isNotEmpty(),
                                onClick = {
                                    if (redoStack.isNotEmpty()) {
                                        undoStack.add(EditorSnapshot(localDoc, bodyFieldValue))
                                        val next = redoStack.removeAt(redoStack.lastIndex)
                                        localDoc = next.doc
                                        bodyFieldValue = next.field
                                        activeInlineStyles = RichTextEngine.stylesAtCursor(localDoc, bodyFieldValue.selection.start)
                                        viewModel.onDocumentChange(localDoc)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        // Confirmation snackbar for explicit save
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp, start = 24.dp, end = 24.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = SurfaceContainerHigh,
                contentColor = Bone,
                shape = RoundedCornerShape(9999.dp)
            )
        }

        // Unsaved changes prompt on Back
        if (showUnsavedDialog) {
            AlertDialog(
                onDismissRequest = { showUnsavedDialog = false },
                containerColor = SurfaceContainerHigh,
                title = { Text("Save changes?", color = Bone) },
                text = {
                    Text(
                        "You have unsaved edits in this ${if (state.kind == "note") "note" else "story"}.",
                        color = WarmGray
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showUnsavedDialog = false
                            triggerSave(exitAfter = true)
                        }
                    ) {
                        Text("Save", color = Terracotta)
                    }
                },
                dismissButton = {
                    Row {
                        TextButton(
                            onClick = {
                                showUnsavedDialog = false
                                viewModel.discardAndClose(onDone = onBack)
                            }
                        ) {
                            Text("Discard", color = Terracotta)
                        }
                        TextButton(onClick = { showUnsavedDialog = false }) {
                            Text("Cancel", color = WarmGray)
                        }
                    }
                }
            )
        }

        // Inline dialog for adding Tag, Person, or Location
        val dialogMode = activeDialog
        if (dialogMode != null) {
            val titleText = when (dialogMode) {
                MetaDialogMode.Tag -> "Add Tag"
                MetaDialogMode.Person -> "Add Person"
                MetaDialogMode.Location -> "Set Location"
            }
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                containerColor = SurfaceContainerHigh,
                title = { Text(text = titleText, color = Bone) },
                text = {
                    OutlinedTextField(
                        value = dialogInput,
                        onValueChange = { dialogInput = it },
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = when (dialogMode) {
                                    MetaDialogMode.Tag -> "e.g. morning"
                                    MetaDialogMode.Person -> "e.g. Maya"
                                    MetaDialogMode.Location -> "e.g. Alder Park"
                                },
                                color = WarmGray
                            )
                        }
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            when (dialogMode) {
                                MetaDialogMode.Tag -> viewModel.addTag(dialogInput)
                                MetaDialogMode.Person -> viewModel.addPerson(dialogInput)
                                MetaDialogMode.Location -> viewModel.updateLocation(dialogInput)
                            }
                            activeDialog = null
                        }
                    ) {
                        Text("Save", color = Terracotta)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { activeDialog = null }) {
                        Text("Cancel", color = WarmGray)
                    }
                }
            )
        }
    }
}

@Composable
private fun TextFormatButton(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .pressScale(0.88f)
            .size(36.dp)
            .clip(CircleShape)
            .background(if (active) Terracotta.copy(alpha = 0.28f) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) Bone else WarmGray
        )
    }
}

@Composable
private fun EditorTopIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color = Bone,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .pressScale(0.9f)
            .size(40.dp)
            .clip(CircleShape)
            .background(GlassSurfaceDark)
            .border(0.75.dp, GlassBorderDark, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun EditorMetaPill(
    icon: ImageVector,
    label: String,
    isMono: Boolean = false,
    textColor: Color = WarmGray,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(9999.dp))
            .background(GlassSurfaceDark)
            .border(0.75.dp, GlassBorderDark, RoundedCornerShape(9999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Terracotta,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            style = if (isMono) MonoSmall else MaterialTheme.typography.labelMedium,
            color = textColor
        )
    }
}

@Composable
private fun RemovableMetaPill(
    label: String,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(9999.dp))
            .background(Terracotta.copy(alpha = 0.22f))
            .border(0.75.dp, GlassBorderDark, RoundedCornerShape(9999.dp))
            .clickable(onClick = onRemove)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Bone
        )
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Remove $label",
            tint = WarmGray,
            modifier = Modifier.size(12.dp)
        )
    }
}

@Composable
private fun AttachmentPlaceholderTile(variant: Int) {
    val brush = if (variant % 2 == 0) {
        Brush.linearGradient(listOf(Color(0xFF2B231D), SurfaceContainerHigh))
    } else {
        Brush.linearGradient(listOf(Color(0xFF1F2426), SurfaceContainerHigh))
    }
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(brush)
            .border(0.75.dp, GlassBorderDark, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.Image,
            contentDescription = "Attachment placeholder",
            tint = WarmGray.copy(alpha = 0.55f),
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun AddAttachmentTile(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .pressScale(0.94f)
            .size(72.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(GlassSurfaceDark)
            .border(0.75.dp, GlassBorderDark, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.AddPhotoAlternate,
                contentDescription = "Add image attachment",
                tint = Terracotta,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "Add",
                style = MaterialTheme.typography.labelSmall,
                color = WarmGray
            )
        }
    }
}

@Composable
private fun FormatIconButton(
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
            .background(if (active) Terracotta.copy(alpha = 0.28f) else Color.Transparent)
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
