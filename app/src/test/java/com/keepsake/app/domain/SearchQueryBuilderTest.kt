package com.keepsake.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchQueryBuilderTest {

    @Test
    fun emptyOrWhitespaceInputReturnsBrowseMode() {
        val result = SearchQueryBuilder.build("   \t  ")
        assertTrue(result.isBrowseMode)
        assertNull(result.strictQuery)
        assertNull(result.relaxedQuery)
    }

    @Test
    fun singleTokenBuildsStrictPrefixWithoutRelaxedQuery() {
        val result = SearchQueryBuilder.build("cedar")
        assertEquals(listOf("cedar"), result.tokens)
        assertEquals("cedar*", result.strictQuery)
        assertNull(result.relaxedQuery)
    }

    @Test
    fun stripsFts5SyntaxOperatorsSafely() {
        val result = SearchQueryBuilder.build("\"cedar\"* AND (frost:near)")
        // "AND" is stripped as a stop word because > 2 tokens remain; FTS operators removed.
        assertEquals(listOf("cedar", "frostnear"), result.tokens)
        assertEquals("cedar* frostnear*", result.strictQuery)
        assertEquals("cedar* OR frostnear*", result.relaxedQuery)
    }

    @Test
    fun removesStopWordsOnlyWhenMoreThanTwoTokens() {
        val twoTokens = SearchQueryBuilder.build("the cedar")
        assertEquals(listOf("the", "cedar"), twoTokens.tokens)

        val threeTokens = SearchQueryBuilder.build("the morning in cedar")
        assertEquals(listOf("morning", "cedar"), threeTokens.tokens)
        assertEquals("morning* cedar*", threeTokens.strictQuery)
        assertEquals("morning* OR cedar*", threeTokens.relaxedQuery)
    }

    @Test
    fun keepsOriginalTokensWhenStopWordStrippingWouldEmptyResult() {
        val result = SearchQueryBuilder.build("the and or")
        assertEquals(listOf("the", "and", "or"), result.tokens)
        assertEquals("the* and* or*", result.strictQuery)
    }

    @Test
    fun preservesUnicodeLettersAndCombiningMarks() {
        val result = SearchQueryBuilder.build("कैमरा café")
        assertEquals(listOf("कैमरा", "café"), result.tokens)
        assertEquals("कैमरा* café*", result.strictQuery)
    }

    @Test
    fun purePunctuationInputReturnsBrowseMode() {
        val result = SearchQueryBuilder.build("*** \"\" () :")
        assertTrue(result.isBrowseMode)
    }
}
