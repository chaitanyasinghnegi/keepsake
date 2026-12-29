package com.keepsake.app.data.db.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.RawQuery
import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery

data class FtsSearchRow(
    @ColumnInfo(name = "ref_id") val refId: String,
    @ColumnInfo(name = "ref_type") val refType: String,
    @ColumnInfo(name = "body_snip") val bodySnippet: String,
    @ColumnInfo(name = "title_hl") val titleHighlight: String,
    val rank: Double
)

@Dao
interface SearchDao {

    @RawQuery
    suspend fun searchRaw(query: SupportSQLiteQuery): List<FtsSearchRow>

    suspend fun searchFts(ftsQuery: String, limit: Int = 500): List<FtsSearchRow> {
        val sql = """
            SELECT ref_id, ref_type,
                   snippet(search_index, char(2), char(3), '...', 3, 16) AS body_snip,
                   snippet(search_index, char(2), char(3), '', 2, 32)    AS title_hl,
                   CAST(-rowid AS REAL)                                  AS rank
            FROM search_index
            WHERE search_index MATCH ?
            ORDER BY rowid DESC
            LIMIT ?
        """.trimIndent()
        return searchRaw(SimpleSQLiteQuery(sql, arrayOf(ftsQuery, limit)))
    }
}
