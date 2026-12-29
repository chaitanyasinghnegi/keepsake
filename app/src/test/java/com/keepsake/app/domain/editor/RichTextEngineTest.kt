package com.keepsake.app.domain.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RichTextEngineTest {

    @Test
    fun insertingTextWithActiveStyleCreatesAndExpandsSpan() {
        val doc0 = RichTextDocument(text = "Hello ")
        val doc1 = RichTextEngine.applyEdit(
            doc = doc0,
            newText = "Hello bold",
            activeInlineStyles = setOf(InlineStyle.BOLD)
        )
        assertEquals("Hello bold", doc1.text)
        assertEquals(listOf(InlineSpan(6, 10, InlineStyle.BOLD)), doc1.inlineSpans)

        // Continuing to type with BOLD active merges into one clean span
        val doc2 = RichTextEngine.applyEdit(
            doc = doc1,
            newText = "Hello bold!",
            activeInlineStyles = setOf(InlineStyle.BOLD)
        )
        assertEquals(listOf(InlineSpan(6, 11, InlineStyle.BOLD)), doc2.inlineSpans)
    }

    @Test
    fun insertingBeforeExistingSpanShiftsSpanRight() {
        val doc = RichTextDocument(
            text = "world",
            inlineSpans = listOf(InlineSpan(0, 5, InlineStyle.ITALIC))
        )
        val updated = RichTextEngine.applyEdit(
            doc = doc,
            newText = "hello world",
            activeInlineStyles = emptySet()
        )
        assertEquals(listOf(InlineSpan(6, 11, InlineStyle.ITALIC)), updated.inlineSpans)
    }

    @Test
    fun togglingInlineStyleOffSplitsSpanCleanly() {
        val doc = RichTextDocument(
            text = "hello brave world",
            inlineSpans = listOf(InlineSpan(0, 17, InlineStyle.BOLD))
        )
        val split = RichTextEngine.toggleInlineStyle(doc, 6, 11, InlineStyle.BOLD)
        assertEquals(
            listOf(
                InlineSpan(0, 6, InlineStyle.BOLD),
                InlineSpan(11, 17, InlineStyle.BOLD)
            ),
            split.inlineSpans
        )
    }

    @Test
    fun enterOnBulletLineContinuesListAndEmptyBulletExits() {
        val start = RichTextDocument(
            text = "First item",
            blockStyles = mapOf(0 to BlockStyle.BULLET_LIST)
        )
        val next = RichTextEngine.applyEdit(start, "First item\n", emptySet())
        assertEquals(BlockStyle.BULLET_LIST, next.blockStyles[0])
        assertEquals(BlockStyle.BULLET_LIST, next.blockStyles[1])

        // Pressing Enter on empty second bullet exits list back to NORMAL
        val exited = RichTextEngine.applyEdit(next, "First item\n\n", emptySet())
        assertEquals(BlockStyle.BULLET_LIST, exited.blockStyles[0])
        assertEquals(null, exited.blockStyles[1])
    }

    @Test
    fun codecRoundTripsJsonAndHandlesLegacyPlainText() {
        val original = RichTextDocument(
            text = "Morning tea\nRead 20 pages",
            inlineSpans = listOf(
                InlineSpan(0, 7, InlineStyle.BOLD),
                InlineSpan(8, 11, InlineStyle.ITALIC)
            ),
            blockStyles = mapOf(
                0 to BlockStyle.H1,
                1 to BlockStyle.CHECKLIST_UNCHECKED
            )
        )
        val encoded = RichTextCodec.encode(original)
        val decoded = RichTextCodec.decode(encoded)
        assertEquals(original, decoded)

        // Legacy non-JSON draft gracefully decodes as plain text
        val legacy = RichTextCodec.decode("Just plain text note")
        assertEquals("Just plain text note", legacy.text)
        assertTrue(legacy.inlineSpans.isEmpty())
        assertTrue(legacy.blockStyles.isEmpty())
    }

    @Test
    fun togglingChecklistOnEmptyAndNonEmptyLines() {
        val empty = RichTextEngine.toggleBlockStyle(RichTextDocument(""), 0, BlockStyle.CHECKLIST_UNCHECKED)
        assertEquals(BlockStyle.CHECKLIST_UNCHECKED, empty.blockStyles[0])

        val withText = RichTextEngine.toggleBlockStyle(RichTextDocument("Buy milk"), 4, BlockStyle.CHECKLIST_UNCHECKED)
        assertEquals(BlockStyle.CHECKLIST_UNCHECKED, withText.blockStyles[0])
        assertEquals("Buy milk", withText.text)
    }

    @Test
    fun enterOnChecklistSplitsTrailingTextOntoNewUncheckedLine() {
        val doc = RichTextDocument(
            text = "Buy milk and eggs",
            blockStyles = mapOf(0 to BlockStyle.CHECKLIST_UNCHECKED)
        )
        val (afterEnter, newCursor) = RichTextEngine.handleEnterAt(doc, cursorOffset = 9)
        assertEquals("Buy milk \nand eggs", afterEnter.text)
        assertEquals(10, newCursor)
        assertEquals(BlockStyle.CHECKLIST_UNCHECKED, afterEnter.blockStyles[0])
        assertEquals(BlockStyle.CHECKLIST_UNCHECKED, afterEnter.blockStyles[1])
    }

    @Test
    fun enterOnEmptyChecklistExitsBackToNormalWithoutNewLine() {
        val doc = RichTextDocument(
            text = "First\n",
            blockStyles = mapOf(
                0 to BlockStyle.CHECKLIST_UNCHECKED,
                1 to BlockStyle.CHECKLIST_UNCHECKED
            )
        )
        val (afterEnter, newCursor) = RichTextEngine.handleEnterAt(doc, cursorOffset = 6)
        assertEquals("First\n", afterEnter.text) // No extra newline added
        assertEquals(6, newCursor)
        assertEquals(BlockStyle.CHECKLIST_UNCHECKED, afterEnter.blockStyles[0])
        assertEquals(null, afterEnter.blockStyles[1]) // Exited back to NORMAL
    }

    @Test
    fun typingOnChecklistLineKeepsStyleAligned() {
        val empty = RichTextDocument(text = "", blockStyles = mapOf(0 to BlockStyle.CHECKLIST_UNCHECKED))
        val typed = RichTextEngine.applyEdit(empty, "Walk dog", emptySet())
        assertEquals("Walk dog", typed.text)
        assertEquals(BlockStyle.CHECKLIST_UNCHECKED, typed.blockStyles[0])
    }
}
