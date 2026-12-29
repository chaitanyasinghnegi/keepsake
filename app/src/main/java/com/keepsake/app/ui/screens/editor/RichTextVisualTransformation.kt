package com.keepsake.app.ui.screens.editor

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp
import com.keepsake.app.domain.editor.BlockStyle
import com.keepsake.app.domain.editor.InlineStyle
import com.keepsake.app.domain.editor.RichTextDocument
import com.keepsake.app.ui.theme.Bone
import com.keepsake.app.ui.theme.KeepsakeSerif
import com.keepsake.app.ui.theme.Terracotta
import com.keepsake.app.ui.theme.WarmGray

/**
 * Live WYSIWYG VisualTransformation that renders [RichTextDocument] inline spans
 * and block prefixes (H1, H2, Bullet, Numbered, Checklist, Blockquote) with an
 * exact monotonic [OffsetMapping] so cursor placement and editing never drift.
 */
class RichTextVisualTransformation(
    private val document: RichTextDocument
) : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val lines = raw.split('\n')

        val origToTrans = IntArray(raw.length + 1)
        val transPrefixOffsets = mutableListOf<Int>() // length of prefix per line
        var origCursor = 0
        var transCursor = 0
        var numberedCounter = 0

        val transformed = buildAnnotatedString {
            for (lineIndex in lines.indices) {
                val line = lines[lineIndex]
                val blockStyle = document.blockStyles[lineIndex] ?: BlockStyle.NORMAL

                val prefix = when (blockStyle) {
                    BlockStyle.BULLET_LIST -> "•  "
                    BlockStyle.NUMBERED_LIST -> {
                        numberedCounter += 1
                        "$numberedCounter.  "
                    }
                    BlockStyle.CHECKLIST_UNCHECKED -> "☐  "
                    BlockStyle.CHECKLIST_CHECKED -> "☑  "
                    BlockStyle.BLOCKQUOTE -> "│  "
                    else -> ""
                }
                if (blockStyle != BlockStyle.NUMBERED_LIST) {
                    numberedCounter = 0
                }

                transPrefixOffsets.add(prefix.length)

                if (prefix.isNotEmpty()) {
                    pushStyle(
                        SpanStyle(
                            color = Terracotta,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    append(prefix)
                    pop()
                    transCursor += prefix.length
                }

                // Map start of line in original text -> right after prefix in transformed text
                origToTrans[origCursor] = transCursor

                val lineStyle = when (blockStyle) {
                    BlockStyle.H1 -> SpanStyle(
                        fontFamily = KeepsakeSerif,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Bone
                    )
                    BlockStyle.H2 -> SpanStyle(
                        fontFamily = KeepsakeSerif,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Bone
                    )
                    BlockStyle.BLOCKQUOTE -> SpanStyle(
                        fontStyle = FontStyle.Italic,
                        color = WarmGray
                    )
                    BlockStyle.CHECKLIST_CHECKED -> SpanStyle(
                        color = WarmGray.copy(alpha = 0.65f),
                        textDecoration = TextDecoration.LineThrough
                    )
                    else -> null
                }

                if (lineStyle != null) pushStyle(lineStyle)
                append(line)
                if (lineStyle != null) pop()

                for (i in 1..line.length) {
                    origToTrans[origCursor + i] = transCursor + i
                }

                origCursor += line.length
                transCursor += line.length

                if (lineIndex < lines.lastIndex) {
                    append('\n')
                    origCursor += 1
                    transCursor += 1
                    origToTrans[origCursor] = transCursor
                }
            }

            // Apply inline spans mapped cleanly into transformed coordinates
            for (span in document.inlineSpans) {
                val tStart = origToTrans[span.start.coerceIn(0, raw.length)]
                val tEnd = origToTrans[span.end.coerceIn(0, raw.length)]
                if (tEnd <= tStart) continue
                val spanStyle = when (span.style) {
                    InlineStyle.BOLD -> SpanStyle(fontWeight = FontWeight.Bold)
                    InlineStyle.ITALIC -> SpanStyle(fontStyle = FontStyle.Italic)
                    InlineStyle.UNDERLINE -> SpanStyle(textDecoration = TextDecoration.Underline)
                    InlineStyle.STRIKETHROUGH -> SpanStyle(textDecoration = TextDecoration.LineThrough)
                }
                addStyle(spanStyle, tStart, tEnd)
            }
        }

        val totalTransLen = transformed.length

        // Build exact inverse table (transformed -> original)
        val transToOrig = IntArray(totalTransLen + 1)
        var lastOrig = 0
        var mapIdx = 0
        for (o in 0..raw.length) {
            val mappedT = origToTrans[o]
            while (mapIdx <= mappedT && mapIdx <= totalTransLen) {
                transToOrig[mapIdx] = if (mapIdx < mappedT) lastOrig else o
                mapIdx++
            }
            lastOrig = o
        }
        while (mapIdx <= totalTransLen) {
            transToOrig[mapIdx] = raw.length
            mapIdx++
        }

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return origToTrans[offset.coerceIn(0, raw.length)].coerceIn(0, totalTransLen)
            }

            override fun transformedToOriginal(offset: Int): Int {
                return transToOrig[offset.coerceIn(0, totalTransLen)].coerceIn(0, raw.length)
            }
        }

        return TransformedText(transformed, offsetMapping)
    }
}
