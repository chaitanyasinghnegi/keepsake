package com.keepsake.app.domain

/**
 * Result of building FTS5 queries from raw user input.
 * - [strictQuery] joins all tokens with implicit AND prefix matching (`"tok"*`).
 * - [relaxedQuery] joins tokens with OR prefix matching when there are >= 2 tokens.
 */
data class SearchQueries(
    val tokens: List<String>,
    val strictQuery: String?,
    val relaxedQuery: String?
) {
    val isBrowseMode: Boolean get() = tokens.isEmpty()
}

/**
 * Pure Kotlin FTS5 query builder implementing SPEC.md Section 5.2:
 * 1. Trim input (empty => browse mode).
 * 2. Split on whitespace; keep only Unicode letters, numbers, and combining marks.
 * 3. If > 2 tokens remain, strip English stop words (keeping originals if all stripped).
 * 4. Strict query: wrap each token in double quotes with trailing `*` (implicit AND).
 * 5. Relaxed query (when >= 2 tokens): same tokens joined with ` OR `.
 */
object SearchQueryBuilder {

    private val STOP_WORDS = setOf(
        "a", "an", "the", "i", "to", "of", "in", "on", "at", "for",
        "and", "or", "is", "was", "my", "me", "we", "it", "that", "this", "with"
    )

    private val COMBINING_MARK_TYPES = setOf(
        Character.NON_SPACING_MARK.toInt(),
        Character.COMBINING_SPACING_MARK.toInt(),
        Character.ENCLOSING_MARK.toInt()
    )

    fun build(rawInput: String): SearchQueries {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return SearchQueries(tokens = emptyList(), strictQuery = null, relaxedQuery = null)
        }

        val sanitizedTokens = trimmed
            .split(Regex("\\s+"))
            .mapNotNull { sanitizeToken(it).takeIf(String::isNotEmpty) }

        if (sanitizedTokens.isEmpty()) {
            return SearchQueries(tokens = emptyList(), strictQuery = null, relaxedQuery = null)
        }

        val finalTokens = if (sanitizedTokens.size > 2) {
            val withoutStopWords = sanitizedTokens.filterNot { it.lowercase() in STOP_WORDS }
            if (withoutStopWords.isEmpty()) sanitizedTokens else withoutStopWords
        } else {
            sanitizedTokens
        }

        // FTS4 prefix syntax uses unquoted `token*` (lowercase prevents uppercase AND/OR/NOT/NEAR operator parsing).
        val prefixTerms = finalTokens.map { "${it.lowercase()}*" }
        val strictQuery = prefixTerms.joinToString(" ")
        val relaxedQuery = if (finalTokens.size >= 2) {
            prefixTerms.joinToString(" OR ")
        } else {
            null
        }

        return SearchQueries(
            tokens = finalTokens,
            strictQuery = strictQuery,
            relaxedQuery = relaxedQuery
        )
    }

    private fun sanitizeToken(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            if (ch.isLetter() || ch.isDigit() || Character.getType(ch) in COMBINING_MARK_TYPES) {
                sb.append(ch)
            }
        }
        return sb.toString()
    }
}
