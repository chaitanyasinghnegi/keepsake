package com.keepsake.app.ui.screens.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.keepsake.app.ui.components.GlassCard
import com.keepsake.app.ui.components.SegmentedPill
import com.keepsake.app.ui.components.SelectionActionBar
import com.keepsake.app.ui.components.editorialEnter
import com.keepsake.app.ui.components.pressScale
import com.keepsake.app.ui.screens.editor.buildRichTextPreview
import com.keepsake.app.ui.theme.Bone
import com.keepsake.app.ui.theme.GlassBorderDark
import com.keepsake.app.ui.theme.GlassSurfaceDark
import com.keepsake.app.ui.theme.MonoSmall
import com.keepsake.app.ui.theme.SurfaceContainerHigh
import com.keepsake.app.ui.theme.Terracotta
import com.keepsake.app.ui.theme.WarmGray
import kotlinx.coroutines.launch
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val StoryToStoryGap = 12.dp
private val MonthSectionGap = 148.dp

@Composable
fun HomeScreen(
    onSwitchToEvents: () -> Unit,
    modifier: Modifier = Modifier,
    onCreateStory: () -> Unit = {},
    onOpenStory: (String) -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val inSelectionMode = selectedIds.isNotEmpty()

    BackHandler(enabled = inSelectionMode) {
        selectedIds = emptySet()
    }

    val groupedByMonth = state.stories.groupBy { it.monthHeader }
    val monthFormatter = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH) }
    val currentYm = remember { YearMonth.now() }
    val currentMonthHeader = remember(currentYm) {
        currentYm.format(monthFormatter).uppercase(Locale.ENGLISH)
    }
    val threeMonthHeaders = remember(currentYm) {
        (0L..2L).map { offset ->
            currentYm.minusMonths(offset).format(monthFormatter).uppercase(Locale.ENGLISH)
        }
    }

    // Build ordered list of month sections: at least the 3 consecutive months, plus any older months with stories.
    val allMonthSections = remember(groupedByMonth, threeMonthHeaders) {
        val extras = groupedByMonth.keys.filterNot { it in threeMonthHeaders }
        threeMonthHeaders + extras
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Unified single LazyColumn with identical fixed spacing in both empty & populated states:
        // StoryToStoryGap (12dp) inside a month; MonthSectionGap (148dp) between months.
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 24.dp,
                bottom = 140.dp
            )
        ) {
            item(key = "home_header") {
                if (inSelectionMode) {
                    SelectionActionBar(
                        selectedCount = selectedIds.size,
                        allSelected = selectedIds.size == state.stories.size && state.stories.isNotEmpty(),
                        onCancel = { selectedIds = emptySet() },
                        onSelectAll = {
                            selectedIds = if (selectedIds.size == state.stories.size) {
                                emptySet()
                            } else {
                                state.stories.map { it.id }.toSet()
                            }
                        },
                        onDelete = {
                            val count = selectedIds.size
                            viewModel.deleteMany(selectedIds)
                            selectedIds = emptySet()
                            scope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                snackbarHostState.showSnackbar("Moved $count ${if (count == 1) "story" else "stories"} to Trash")
                            }
                        }
                    )
                } else {
                    HomeHeader(
                        greeting = state.greeting,
                        onSwitchToEvents = onSwitchToEvents
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }

            item(key = "timeline_body") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    // Continuous vertical rail line running behind all month pills and story badges
                    Box(
                        modifier = Modifier
                            .padding(start = 24.dp, top = 12.dp, bottom = 12.dp)
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(Bone.copy(alpha = 0.10f))
                    )

                    Column(modifier = Modifier.fillMaxWidth()) {
                        allMonthSections.forEachIndexed { sectionIndex, monthHeader ->
                            if (sectionIndex > 0) {
                                Spacer(modifier = Modifier.height(MonthSectionGap))
                            }

                            val isCurrent = monthHeader == currentMonthHeader
                            MonthDividerPill(
                                text = monthHeader,
                                isCurrent = isCurrent
                            )

                            val storiesInMonth = groupedByMonth[monthHeader].orEmpty()
                            if (storiesInMonth.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(14.dp))
                                storiesInMonth.forEachIndexed { storyIndex, story ->
                                    if (storyIndex > 0) {
                                        Spacer(modifier = Modifier.height(StoryToStoryGap))
                                    }
                                    val isSelected = story.id in selectedIds
                                    TimelineStoryRow(
                                        story = story,
                                        isSelected = isSelected,
                                        inSelectionMode = inSelectionMode,
                                        onClick = {
                                            if (inSelectionMode) {
                                                selectedIds = if (isSelected) selectedIds - story.id else selectedIds + story.id
                                            } else {
                                                onOpenStory(story.id)
                                            }
                                        },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            selectedIds = if (isSelected) selectedIds - story.id else selectedIds + story.id
                                        },
                                        onToggleFavorite = { viewModel.toggleFavorite(story.id) },
                                        modifier = Modifier.editorialEnter(storyIndex)
                                    )
                                }
                            } else if (!state.isLoading && isCurrent && state.stories.isEmpty()) {
                                Spacer(modifier = Modifier.height(14.dp))
                                GlassCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .pressScale(0.97f)
                                        .clickable(onClick = onCreateStory),
                                    contentPadding = PaddingValues(28.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "No stories yet",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Bone
                                        )
                                        Text(
                                            text = "Tap here or + to write your first offline story.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = WarmGray,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!inSelectionMode) {
            FloatingActionButton(
                onClick = onCreateStory,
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
                    contentDescription = "Create new story",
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
}

@Composable
private fun HomeHeader(
    greeting: String,
    onSwitchToEvents: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = greeting,
            style = MaterialTheme.typography.displayMedium,
            color = Bone
        )
        SegmentedPill(
            firstLabel = "Stories",
            secondLabel = "Events",
            selectedIndex = 0,
            onSelect = { index ->
                if (index == 1) onSwitchToEvents()
            }
        )
    }
}

@Composable
private fun MonthDividerPill(
    text: String,
    isCurrent: Boolean,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(9999.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                if (isCurrent) Color(0xFF1A1917) else Color(0xFF11100E)
            )
            .border(
                width = 0.75.dp,
                color = if (isCurrent) Bone.copy(alpha = 0.24f) else GlassBorderDark,
                shape = shape
            )
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (isCurrent) Bone.copy(alpha = 0.95f) else Bone.copy(alpha = 0.48f)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TimelineStoryRow(
    story: StoryItemUi,
    isSelected: Boolean,
    inSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val styledPreview = remember(story.id, story.updatedAtUtc) {
        buildRichTextPreview(story.bodyDelta, story.preview)
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        // Circular day badge centered over the continuous vertical rail
        Box(
            modifier = Modifier
                .size(48.dp)
                .then(
                    if (story.isToday) {
                        Modifier
                            .clip(CircleShape)
                            .background(Terracotta)
                    } else {
                        Modifier
                            .clip(CircleShape)
                            .background(Color(0xFF131211))
                            .border(1.dp, GlassBorderDark, CircleShape)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = story.dayOfWeek,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (story.isToday) Bone else WarmGray
                )
                Text(
                    text = story.dayNumber,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = Bone
                )
            }
        }

        // Fixed-height frosted glass story card with live formatted preview & multi-select
        GlassCard(
            modifier = Modifier
                .weight(1f)
                .height(152.dp)
                .pressScale(0.97f)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                ),
            borderColor = if (isSelected) Terracotta else null,
            borderWidth = if (isSelected) 1.5.dp else 0.75.dp,
            containerColor = if (isSelected) Terracotta.copy(alpha = 0.08f) else Color.Transparent,
            contentPadding = PaddingValues(16.dp)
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
                            text = story.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Bone,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )
                        if (inSelectionMode) {
                            SelectionCheckCircle(selected = isSelected)
                        } else {
                            Icon(
                                imageVector = if (story.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (story.isFavorite) "Favorited" else "Not favorited",
                                tint = if (story.isFavorite) Terracotta else WarmGray.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .size(19.dp)
                                    .pressScale(0.85f)
                                    .clickable(onClick = onToggleFavorite)
                            )
                        }
                    }

                    if (styledPreview.isNotEmpty()) {
                        Text(
                            text = styledPreview,
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmGray,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (story.tags.isNotEmpty() || story.people.isNotEmpty()) {
                    val meta = (story.tags + story.people).joinToString("  ·  ")
                    Text(
                        text = meta,
                        style = MonoSmall,
                        color = WarmGray.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectionCheckCircle(selected: Boolean) {
    Box(
        modifier = Modifier
            .size(20.dp)
            .clip(CircleShape)
            .then(
                if (selected) {
                    Modifier.background(Terracotta)
                } else {
                    Modifier.border(1.5.dp, Bone.copy(alpha = 0.45f), CircleShape)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Selected",
                tint = Bone,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}
