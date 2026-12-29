package com.keepsake.app.ui.screens.search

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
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
import com.keepsake.app.ui.theme.HighlightMatchBg
import com.keepsake.app.ui.theme.MonoSmall
import com.keepsake.app.ui.theme.Terracotta
import com.keepsake.app.ui.theme.WarmGray

private val searchFilters = listOf("All", "Stories", "Notes", "Events", "Favorites")
private val sortOptions = listOf("Relevance", "Newest", "Oldest")

private const val MATCH_START = '\u0002'
private const val MATCH_END = '\u0003'

@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onOpenEntry: (String) -> Unit,
    modifier: Modifier = Modifier,
    onOpenEvent: (String) -> Unit = {},
    viewModel: SearchViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 20.dp,
            bottom = 128.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Auto-focused Frosted-Glass Search Bar
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                borderColor = if (state.query.isNotEmpty()) Terracotta.copy(alpha = 0.7f) else GlassBorderDark,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = WarmGray,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        if (state.query.isEmpty()) {
                            Text(
                                text = "Search stories, notes, events...",
                                style = MaterialTheme.typography.bodyLarge,
                                color = WarmGray
                            )
                        }
                        BasicTextField(
                            value = state.query,
                            onValueChange = { viewModel.onQueryChange(it) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = Bone),
                            cursorBrush = SolidColor(Bone),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                        )
                    }

                    if (state.query.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable { viewModel.onQueryChange("") },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search query",
                                tint = WarmGray,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Horizontal Filter Chip Row + Result Count / Sort Toggle
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(searchFilters) { filter ->
                        val selected = state.selectedFilter == filter
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9999.dp))
                                .background(if (selected) Terracotta else GlassSurfaceDark)
                                .then(
                                    if (!selected) {
                                        Modifier.border(1.dp, GlassBorderDark, RoundedCornerShape(9999.dp))
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { viewModel.selectFilter(filter) }
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = filter,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) Bone else WarmGray
                            )
                        }
                    }
                }

                if (state.query.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${state.hits.size} offline ${if (state.hits.size == 1) "match" else "matches"}",
                            style = MonoSmall,
                            color = WarmGray
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9999.dp))
                                .clickable { viewModel.cycleSort() }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Sort: ${sortOptions[state.sortIndex]}",
                                style = MaterialTheme.typography.labelMedium,
                                color = WarmGray
                            )
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = "Cycle sort order",
                                tint = WarmGray,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Highlighted FTS5 Search Result Cards
        items(state.hits, key = { "${it.kind.name}_${it.id}" }) { hit ->
            SearchResultCard(
                hit = hit,
                onClick = {
                    if (hit.kind == SearchHitKind.Event) {
                        onOpenEvent(hit.id)
                    } else {
                        onOpenEntry(hit.id)
                    }
                }
            )
        }

        if (state.query.isBlank()) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(24.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Offline FTS5 Search",
                            style = MaterialTheme.typography.titleMedium,
                            color = Bone
                        )
                        Text(
                            text = "Search across stories, notes, tags, people, and events — all on device.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmGray,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else if (state.hits.isEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(24.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "No offline matches",
                            style = MaterialTheme.typography.titleMedium,
                            color = Bone
                        )
                        Text(
                            text = "Try a shorter keyword or switch the filter to All.",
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

@Composable
private fun SearchResultCard(
    hit: SearchHitUi,
    onClick: () -> Unit
) {
    val typeIcon = when (hit.kind) {
        SearchHitKind.Story -> Icons.Outlined.AutoStories
        SearchHitKind.Note -> Icons.Outlined.EditNote
        SearchHitKind.Event -> Icons.Outlined.Event
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .editorialEnter()
            .pressScale(0.97f)
            .clickable(onClick = onClick),
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9999.dp))
                        .background(
                            if (hit.kind == SearchHitKind.Story) Terracotta.copy(alpha = 0.25f)
                            else GlassSurfaceDark
                        )
                        .border(1.dp, GlassBorderDark, RoundedCornerShape(9999.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = typeIcon,
                        contentDescription = null,
                        tint = Terracotta,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = hit.kind.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = Bone
                    )
                }

                if (hit.dateLabel.isNotBlank()) {
                    Text(
                        text = hit.dateLabel,
                        style = MonoSmall,
                        color = WarmGray
                    )
                }
            }

            Text(
                text = parseFtsMarkers(hit.rawTitle),
                style = MaterialTheme.typography.titleMedium,
                color = Bone
            )
            if (hit.rawSnippet.isNotBlank()) {
                Text(
                    text = parseFtsMarkers(hit.rawSnippet),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmGray
                )
            }
        }
    }
}

/**
 * Splits FTS5 `char(2)` / `char(3)` match markers and renders highlighted spans
 * using a subtle translucent terracotta background and bold bone text.
 */
private fun parseFtsMarkers(raw: String): AnnotatedString {
    return buildAnnotatedString {
        var inMatch = false
        for (ch in raw) {
            when (ch) {
                MATCH_START -> {
                    if (!inMatch) {
                        pushStyle(
                            SpanStyle(
                                background = HighlightMatchBg,
                                color = Bone,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        inMatch = true
                    }
                }
                MATCH_END -> {
                    if (inMatch) {
                        pop()
                        inMatch = false
                    }
                }
                else -> append(ch)
            }
        }
        if (inMatch) pop()
    }
}
