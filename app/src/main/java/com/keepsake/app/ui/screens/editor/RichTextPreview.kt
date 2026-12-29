package com.keepsake.app.ui.screens.editor

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import com.keepsake.app.domain.editor.BlockStyle
import com.keepsake.app.domain.editor.InlineStyle
import com.keepsake.app.domain.editor.RichTextCodec
import com.keepsake.app.ui.theme.Bone
import com.keepsake.app.ui.theme.Terracotta
import com.keepsake.app.ui.theme.WarmGray

/**
 * Decodes [bodyDelta] JSON via [RichTextCodec] and builds a styled [AnnotatedString]
 * for rendering formatted previews inside HomeScreen Story cards.
 */
fun buildRichTextPreview(bodyDelta: String, fallbackPlainText: String): AnnotatedString {
    val doc = RichTextCodec.decode(bodyDelta, fallbackPlainText)
    val raw = doc.text
    if (raw.isEmpty()) return AnnotatedString("")

    val lines = raw.split('\n')
    val origToOut = IntArray(raw.length + 1)
    var origCursor = 0
    var outCursor = 0
    var numberedCounter = 0

    return buildAnnotatedString {
        for (lineIndex in lines.indices) {
            val line = lines[lineIndex]
            val blockStyle = doc.blockStyles[lineIndex] ?: BlockStyle.NORMAL

            val prefix = when (blockStyle) {
                BlockStyle.BULLET_LIST -> "• "
                BlockStyle.NUMBERED_LIST -> {
                    numberedCounter += 1
                    "$numberedCounter. "
                }
                BlockStyle.CHECKLIST_UNCHECKED -> "☐ "
                BlockStyle.CHECKLIST_CHECKED -> "☑ "
                BlockStyle.BLOCKQUOTE -> "│ "
                else -> ""
            }
            if (blockStyle != BlockStyle.NUMBERED_LIST) numberedCounter = 0

            if (prefix.isNotEmpty()) {
                pushStyle(SpanStyle(color = Terracotta, fontWeight = FontWeight.Bold))
                append(prefix)
                pop()
                outCursor += prefix.length
            }

            origToOut[origCursor] = outCursor

            val lineStyle = when (blockStyle) {
                BlockStyle.H1, BlockStyle.H2 -> SpanStyle(fontWeight = FontWeight.SemiBold, color = Bone)
                BlockStyle.BLOCKQUOTE -> SpanStyle(fontStyle = FontStyle.Italic, color = WarmGray)
                BlockStyle.CHECKLIST_CHECKED -> SpanStyle(
                    color = WarmGray.copy(alpha = 0.6f),
                    textDecoration = TextDecoration.LineThrough
                )
                else -> null
            }

            if (lineStyle != null) pushStyle(lineStyle)
            append(line)
            if (lineStyle != null) pop()

            for (i in 1..line.length) {
                origToOut[origCursor + i] = outCursor + i
            }

            origCursor += line.length
            outCursor += line.length

            if (lineIndex < lines.lastIndex) {
                append('\n')
                origCursor += 1
                outCursor += 1
                origToOut[origCursor] = outCursor
            }
        }

        for (span in doc.inlineSpans) {
            val start = origToOut[span.start.coerceIn(0, raw.length)]
            val end = origToOut[span.end.coerceIn(0, raw.length)]
            if (end <= start) continue
            val style = when (span.style) {
                InlineStyle.BOLD -> SpanStyle(fontWeight = FontWeight.Bold, color = Bone.copy(alpha = 0.92f))
                InlineStyle.ITALIC -> SpanStyle(fontStyle = FontStyle.Italic)
                InlineStyle.UNDERLINE -> SpanStyle(textDecoration = TextDecoration.Underline)
                InlineStyle.STRIKETHROUGH -> SpanStyle(textDecoration = TextDecoration.LineThrough)
            }
            addStyle(style, start, end)
        }
    }
}
