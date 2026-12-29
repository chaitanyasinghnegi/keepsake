package com.keepsake.app.domain.editor

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
enum class InlineStyle {
    BOLD,
    ITALIC,
    UNDERLINE,
    STRIKETHROUGH
}

@Serializable
enum class BlockStyle {
    NORMAL,
    H1,
    H2,
    BULLET_LIST,
    NUMBERED_LIST,
    CHECKLIST_UNCHECKED,
    CHECKLIST_CHECKED,
    BLOCKQUOTE
}

@Serializable
data class InlineSpan(
    val start: Int,
    val end: Int,
    val style: InlineStyle
)

/**
 * Pure Kotlin span-based rich text document persisted as JSON in `entries.body_delta`.
 * [text] never contains raw markdown syntax, so `entries.body_plain` stays spotless for FTS4 search.
 * [blockStyles] is keyed by 0-based line/paragraph index.
 */
@Serializable
data class RichTextDocument(
    val text: String = "",
    val inlineSpans: List<InlineSpan> = emptyList(),
    val blockStyles: Map<Int, BlockStyle> = emptyMap()
)

object RichTextCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
    }

    fun encode(doc: RichTextDocument): String {
        val cleaned = doc.copy(
            inlineSpans = RichTextEngine.normalizeSpans(doc.inlineSpans, doc.text.length),
            blockStyles = doc.blockStyles.filterValues { it != BlockStyle.NORMAL }
        )
        return json.encodeToString(cleaned)
    }

    fun decode(rawBodyDelta: String, fallbackPlainText: String = ""): RichTextDocument {
        val candidate = rawBodyDelta.trim()
        if (candidate.startsWith("{")) {
            runCatching {
                val parsed = json.decodeFromString<RichTextDocument>(candidate)
                return parsed.copy(
                    inlineSpans = RichTextEngine.normalizeSpans(parsed.inlineSpans, parsed.text.length),
                    blockStyles = parsed.blockStyles.filterValues { it != BlockStyle.NORMAL }
                )
            }
        }
        // Legacy plain-text or non-JSON draft fallback
        val legacyText = if (rawBodyDelta.isNotEmpty()) rawBodyDelta else fallbackPlainText
        return RichTextDocument(text = legacyText)
    }
}

object RichTextEngine {

    /**
     * Adjusts inline spans and block styles when [doc.text] transitions to [newText].
     * Any newly inserted character range receives [activeInlineStyles].
     */
    fun applyEdit(
        doc: RichTextDocument,
        newText: String,
        activeInlineStyles: Set<InlineStyle>
    ): RichTextDocument {
        val oldText = doc.text
        if (oldText == newText) return doc

        val minLen = minOf(oldText.length, newText.length)
        var prefix = 0
        while (prefix < minLen && oldText[prefix] == newText[prefix]) {
            prefix++
        }

        var suffix = 0
        val maxSuffix = minLen - prefix
        while (suffix < maxSuffix && oldText[oldText.length - 1 - suffix] == newText[newText.length - 1 - suffix]) {
            suffix++
        }

        val removedEnd = oldText.length - suffix
        val insertedEnd = newText.length - suffix
        val delta = insertedEnd - removedEnd

        // 1. Shift / clip existing inline spans
        val shiftedSpans = mutableListOf<InlineSpan>()
        for (span in doc.inlineSpans) {
            val s = span.start
            val e = span.end
            when {
                // Completely before edit
                e <= prefix -> shiftedSpans.add(span)
                // Completely after edit
                s >= removedEnd -> shiftedSpans.add(span.copy(start = s + delta, end = e + delta))
                // Edit happened strictly inside or across the span
                else -> {
                    val newStart = if (s <= prefix) s else insertedEnd
                    val newEnd = if (e >= removedEnd) e + delta else prefix
                    if (newEnd > newStart) {
                        shiftedSpans.add(span.copy(start = newStart, end = newEnd))
                    }
                }
            }
        }

        // 2. Apply active inline styles strictly to newly inserted characters
        if (insertedEnd > prefix && activeInlineStyles.isNotEmpty()) {
            // Remove existing spans of other styles inside the inserted range only if needed;
            // we simply add activeInlineStyles for [prefix, insertedEnd) and merge/normalize.
            for (style in activeInlineStyles) {
                shiftedSpans.add(InlineSpan(prefix, insertedEnd, style))
            }
        }

        // 3. Shift / continue block styles across newline edits
        val updatedBlocks = updateBlockStyles(
            oldText = oldText,
            newText = newText,
            oldBlocks = doc.blockStyles,
            prefix = prefix,
            removedEnd = removedEnd,
            insertedEnd = insertedEnd
        )

        return RichTextDocument(
            text = newText,
            inlineSpans = normalizeSpans(shiftedSpans, newText.length),
            blockStyles = updatedBlocks
        )
    }

    private fun updateBlockStyles(
        oldText: String,
        newText: String,
        oldBlocks: Map<Int, BlockStyle>,
        prefix: Int,
        removedEnd: Int,
        insertedEnd: Int
    ): Map<Int, BlockStyle> {
        val removedSegment = oldText.substring(prefix, removedEnd)
        val insertedSegment = newText.substring(prefix, insertedEnd)

        val removedNewlines = removedSegment.count { it == '\n' }
        val insertedNewlines = insertedSegment.count { it == '\n' }
        val lineDelta = insertedNewlines - removedNewlines

        if (lineDelta == 0) return oldBlocks

        val editedLine = lineIndexAt(oldText, prefix)
        val result = mutableMapOf<Int, BlockStyle>()

        // Handle Enter pressed on a list/checklist line
        if (insertedNewlines == 1 && removedNewlines == 0 && insertedSegment == "\n") {
            val currentStyle = oldBlocks[editedLine] ?: BlockStyle.NORMAL
            val lineRange = lineBounds(oldText, editedLine)
            val lineContent = oldText.substring(lineRange.first, lineRange.second)

            val isListLike = currentStyle == BlockStyle.BULLET_LIST ||
                currentStyle == BlockStyle.NUMBERED_LIST ||
                currentStyle == BlockStyle.CHECKLIST_UNCHECKED ||
                currentStyle == BlockStyle.CHECKLIST_CHECKED

            for ((lineIdx, style) in oldBlocks) {
                when {
                    lineIdx < editedLine -> result[lineIdx] = style
                    lineIdx == editedLine -> {
                        if (isListLike && lineContent.isBlank()) {
                            // Pressing Enter on an empty list item exits the list back to NORMAL
                            // (omit entry so it defaults to NORMAL)
                        } else {
                            result[lineIdx] = style
                        }
                    }
                    else -> result[lineIdx + 1] = style
                }
            }

            if (isListLike && lineContent.isNotBlank()) {
                result[editedLine + 1] = if (currentStyle == BlockStyle.CHECKLIST_CHECKED) {
                    BlockStyle.CHECKLIST_UNCHECKED
                } else {
                    currentStyle
                }
            }

            return result
        }

        // General multi-line insert/delete shift
        for ((lineIdx, style) in oldBlocks) {
            when {
                lineIdx <= editedLine -> result[lineIdx] = style
                lineIdx > editedLine + removedNewlines -> {
                    val target = lineIdx + lineDelta
                    if (target >= 0) result[target] = style
                }
            }
        }
        return result
    }

    /**
     * Toggles [style] across the selected range [start, end).
     * If the entire range already has [style], removes it (splitting partial spans cleanly).
     * Otherwise adds [style] over the entire range.
     */
    fun toggleInlineStyle(
        doc: RichTextDocument,
        rawStart: Int,
        rawEnd: Int,
        style: InlineStyle
    ): RichTextDocument {
        val start = minOf(rawStart, rawEnd).coerceIn(0, doc.text.length)
        val end = maxOf(rawStart, rawEnd).coerceIn(0, doc.text.length)
        if (start >= end) return doc

        val fullyCovered = isRangeCovered(doc.inlineSpans, start, end, style)
        val updated = if (fullyCovered) {
            val remaining = mutableListOf<InlineSpan>()
            for (span in doc.inlineSpans) {
                if (span.style != style || span.end <= start || span.start >= end) {
                    remaining.add(span)
                } else {
                    if (span.start < start) {
                        remaining.add(span.copy(end = start))
                    }
                    if (span.end > end) {
                        remaining.add(span.copy(start = end))
                    }
                }
            }
            remaining
        } else {
            doc.inlineSpans + InlineSpan(start, end, style)
        }

        return doc.copy(inlineSpans = normalizeSpans(updated, doc.text.length))
    }

    fun toggleBlockStyle(
        doc: RichTextDocument,
        cursorOffset: Int,
        style: BlockStyle
    ): RichTextDocument {
        val lineIdx = lineIndexAt(doc.text, cursorOffset)
        val current = doc.blockStyles[lineIdx] ?: BlockStyle.NORMAL
        val next = doc.blockStyles.toMutableMap()
        if (current == style) {
            next.remove(lineIdx)
        } else {
            next[lineIdx] = style
        }
        return doc.copy(blockStyles = next)
    }

    /**
     * Toggles a checklist line between CHECKLIST_UNCHECKED and CHECKLIST_CHECKED.
     */
    fun toggleChecklistLine(
        doc: RichTextDocument,
        lineIndex: Int
    ): RichTextDocument {
        val current = doc.blockStyles[lineIndex] ?: return doc
        val toggled = when (current) {
            BlockStyle.CHECKLIST_UNCHECKED -> BlockStyle.CHECKLIST_CHECKED
            BlockStyle.CHECKLIST_CHECKED -> BlockStyle.CHECKLIST_UNCHECKED
            else -> return doc
        }
        val next = doc.blockStyles.toMutableMap()
        next[lineIndex] = toggled
        return doc.copy(blockStyles = next)
    }

    /**
     * Deterministic Enter handler on a checklist/list line:
     * - If the line has text, splits at [cursorOffset] and moves trailing text to a new
     *   line below with [CHECKLIST_UNCHECKED] (or the current list style), placing cursor at 0 of new line.
     * - If the line is empty, exits list mode back to [NORMAL] WITHOUT inserting a new line or checkbox.
     */
    fun handleEnterAt(
        doc: RichTextDocument,
        cursorOffset: Int
    ): Pair<RichTextDocument, Int> {
        val text = doc.text
        val cursor = cursorOffset.coerceIn(0, text.length)
        val lineIdx = lineIndexAt(text, cursor)
        val (lineStart, lineEnd) = lineBounds(text, lineIdx)
        val lineContent = text.substring(lineStart, lineEnd)
        val currentStyle = doc.blockStyles[lineIdx] ?: BlockStyle.NORMAL

        val isListLike = currentStyle == BlockStyle.BULLET_LIST ||
            currentStyle == BlockStyle.NUMBERED_LIST ||
            currentStyle == BlockStyle.CHECKLIST_UNCHECKED ||
            currentStyle == BlockStyle.CHECKLIST_CHECKED

        if (isListLike && lineContent.isBlank()) {
            // Exit list/checklist back to NORMAL without inserting a newline
            val nextBlocks = doc.blockStyles.toMutableMap()
            nextBlocks.remove(lineIdx)
            return doc.copy(blockStyles = nextBlocks) to cursor
        }

        val updatedText = text.substring(0, cursor) + "\n" + text.substring(cursor)
        val nextDoc = applyEdit(doc, updatedText, emptySet())
        return nextDoc to (cursor + 1)
    }

    fun stylesAtCursor(doc: RichTextDocument, cursorOffset: Int): Set<InlineStyle> {
        if (doc.text.isEmpty()) return emptySet()
        val probe = if (cursorOffset > 0) cursorOffset - 1 else 0
        val result = mutableSetOf<InlineStyle>()
        for (span in doc.inlineSpans) {
            if (probe >= span.start && probe < span.end) {
                result.add(span.style)
            }
        }
        return result
    }

    fun blockStyleAtCursor(doc: RichTextDocument, cursorOffset: Int): BlockStyle {
        val lineIdx = lineIndexAt(doc.text, cursorOffset)
        return doc.blockStyles[lineIdx] ?: BlockStyle.NORMAL
    }

    fun lineIndexAt(text: String, offset: Int): Int {
        val clamped = offset.coerceIn(0, text.length)
        var count = 0
        for (i in 0 until clamped) {
            if (text[i] == '\n') count++
        }
        return count
    }

    fun lineBounds(text: String, targetLine: Int): Pair<Int, Int> {
        var line = 0
        var start = 0
        for (i in text.indices) {
            if (text[i] == '\n') {
                if (line == targetLine) return start to i
                line++
                start = i + 1
            }
        }
        return start to text.length
    }

    fun normalizeSpans(spans: List<InlineSpan>, textLength: Int): List<InlineSpan> {
        if (spans.isEmpty() || textLength <= 0) return emptyList()
        val clamped = spans
            .map { InlineSpan(it.start.coerceIn(0, textLength), it.end.coerceIn(0, textLength), it.style) }
            .filter { it.end > it.start }
            .sortedWith(compareBy({ it.style.ordinal }, { it.start }, { it.end }))

        if (clamped.isEmpty()) return emptyList()

        val merged = mutableListOf<InlineSpan>()
        var current = clamped[0]
        for (i in 1 until clamped.size) {
            val next = clamped[i]
            if (next.style == current.style && next.start <= current.end) {
                current = current.copy(end = maxOf(current.end, next.end))
            } else {
                merged.add(current)
                current = next
            }
        }
        merged.add(current)
        return merged
    }

    private fun isRangeCovered(
        spans: List<InlineSpan>,
        start: Int,
        end: Int,
        style: InlineStyle
    ): Boolean {
        val relevant = spans
            .filter { it.style == style && it.end > start && it.start < end }
            .sortedBy { it.start }
        var coveredUntil = start
        for (span in relevant) {
            if (span.start > coveredUntil) return false
            coveredUntil = maxOf(coveredUntil, span.end)
            if (coveredUntil >= end) return true
        }
        return coveredUntil >= end
    }
}
