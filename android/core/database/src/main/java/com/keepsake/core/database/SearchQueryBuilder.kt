package com.keepsake.core.database

import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery
import com.keepsake.core.model.EntityKind
import com.keepsake.domain.search.SearchCursor
import com.keepsake.domain.search.SearchRequest

/**
 * Builds one ranked candidate batch. Filters and the keyset position are pushed
 * into SQLite as bound parameters; only the number of question marks varies.
 *
 * FTS5 auxiliary functions such as bm25() and snippet() are allowed next to
 * MATCH, in a join and inside a wrapping SELECT, but not with a window function
 * or GROUP BY, so this query returns one row per indexed record and the
 * repository keeps the first row of each document.
 */
internal object SearchQueryBuilder {
    const val BM25 = "bm25(search_index, 1.0, 8.0, 4.0, 3.0)"
    const val HIGHLIGHT = "char(1), char(2), '...'"

    fun page(
        request: SearchRequest,
        fetch: Int,
        cursor: SearchCursor? = request.cursor,
    ): SupportSQLiteQuery {
        val args = mutableListOf<Any?>()
        val filters = mutableListOf("d.deletedAt IS NULL")
        args += request.query.expression
        with(request.filter) {
            if (types.isNotEmpty()) {
                filters += "d.type IN (" + placeholders(types.size) + ")"
                types.map { it.name }.sorted().forEach { args += it }
            }
            if (states.isNotEmpty()) {
                filters += "d.state IN (" + placeholders(states.size) + ")"
                states.map { it.name }.sorted().forEach { args += it }
            }
            createdFrom?.let { filters += "d.createdAt >= ?"; args += it }
            createdTo?.let { filters += "d.createdAt <= ?"; args += it }
            tagId?.let {
                filters += "EXISTS (SELECT 1 FROM document_tags dt " +
                    "WHERE dt.documentId = d.id AND dt.tagId = ?)"
                args += it
            }
            personEntityId?.let {
                filters += entityFilter()
                args += it
                args += EntityKind.PERSON.name
            }
            organizationEntityId?.let {
                filters += entityFilter()
                args += it
                args += EntityKind.ORG.name
            }
            entityId?.let {
                filters += "EXISTS (SELECT 1 FROM document_entities de " +
                    "WHERE de.documentId = d.id AND de.entityId = ?)"
                args += it
            }
            relationshipType?.let {
                filters += "EXISTS (SELECT 1 FROM graph_relationships gr " +
                    "WHERE gr.documentId = d.id AND gr.relationType = ? " +
                    "AND gr.verificationStatus <> 'REJECTED')"
                args += it.name
            }
            if (categories.isNotEmpty()) {
                filters += "search_index.category IN (" + placeholders(categories.size) + ")"
                categories.map { it.name }.sorted().forEach { args += it }
            }
        }

        val keyset = if (cursor == null) {
            ""
        } else {
            args += cursor.score
            args += cursor.score
            args += cursor.rowId
            " WHERE (score > ? OR (score = ? AND rowId > ?))"
        }
        args += fetch

        val snippet = "CASE search_index.category " +
            "WHEN 'TEXT' THEN snippet(search_index, 0, $HIGHLIGHT, 12) " +
            "WHEN 'TITLE' THEN snippet(search_index, 1, $HIGHLIGHT, 12) " +
            "WHEN 'FILENAME' THEN snippet(search_index, 2, $HIGHLIGHT, 12) " +
            "ELSE snippet(search_index, 3, $HIGHLIGHT, 12) END"
        val sql = """
            SELECT documentId, title, fileName, docType, state, snippet, page, chunkId,
                   category, score, rowId, createdAt
            FROM (
                SELECT search_index.document_id AS documentId,
                       d.title AS title, d.name AS fileName,
                       d.type AS docType, d.state AS state,
                       search_index.chunk_id AS chunkId, search_index.page AS page,
                       search_index.category AS category,
                       search_index.created_at AS createdAt,
                       $BM25 AS score,
                       search_index.rowid AS rowId,
                       $snippet AS snippet
                FROM search_index
                INNER JOIN documents d ON d.id = search_index.document_id
                WHERE search_index MATCH ? AND ${filters.joinToString(" AND ")}
            )$keyset
            ORDER BY score ASC, rowId ASC
            LIMIT ?
        """.trimIndent()
        return SimpleSQLiteQuery(sql, args.toTypedArray())
    }

    private fun entityFilter(): String =
        "EXISTS (SELECT 1 FROM document_entities de " +
            "INNER JOIN entities e ON e.id = de.entityId " +
            "WHERE de.documentId = d.id AND e.id = ? AND e.entityType = ?)"

    private fun placeholders(count: Int): String = List(count) { "?" }.joinToString(",")
}
