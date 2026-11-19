package com.keepsake.domain.library

import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.core.model.IngestState

/** Database order for a library page. Names are stable codes used in SQL parameters. */
enum class LibrarySort { RECENT, OLDEST, NAME_ASC, NAME_DESC, LARGEST, SMALLEST }

/** Preset date windows measured backwards from the moment a query is built. */
enum class LibraryDateRange {
    ANY, LAST_WEEK, LAST_MONTH, LAST_YEAR;

    /** Inclusive lower bound in UTC epoch milliseconds, or null when unbounded. */
    fun startFrom(now: Long): Long? = when (this) {
        ANY -> null
        LAST_WEEK -> now - WEEK_MS
        LAST_MONTH -> now - MONTH_MS
        LAST_YEAR -> now - YEAR_MS
    }

    companion object {
        const val WEEK_MS = 7L * 24 * 60 * 60 * 1000
        const val MONTH_MS = 30L * 24 * 60 * 60 * 1000
        const val YEAR_MS = 365L * 24 * 60 * 60 * 1000
    }
}

/**
 * Composable document filters. A null value leaves that dimension unrestricted.
 * [DocType] is the only category in the schema, so it serves as both the category
 * and the file format filter instead of a second parallel definition.
 */
data class LibraryFilter(
    val type: DocType? = null,
    val state: IngestState? = null,
    val dateRange: LibraryDateRange = LibraryDateRange.ANY,
    val tagId: String? = null,
) {
    val isActive: Boolean
        get() = type != null || state != null || dateRange != LibraryDateRange.ANY || tagId != null

    val activeCount: Int
        get() = listOfNotNull(type, state, tagId).size + if (dateRange != LibraryDateRange.ANY) 1 else 0
}

/** Search text plus sort and filters, resolved against a clock when queried. */
data class LibraryQuery(
    val search: String = "",
    val sort: LibrarySort = LibrarySort.RECENT,
    val filter: LibraryFilter = LibraryFilter(),
) {
    val trimmedSearch: String
        get() = search.trim()

    /** SQL arguments for this query. Null means the dimension is unrestricted. */
    fun binding(now: Long): Binding = Binding(
        search = trimmedSearch.ifEmpty { null },
        type = filter.type?.name,
        state = filter.state?.name,
        createdFrom = filter.dateRange.startFrom(now),
        tagId = filter.tagId,
        sort = sort.name,
    )

    /** Immutable set of database arguments describing this query at one instant. */
    data class Binding(
        val search: String?,
        val type: String?,
        val state: String?,
        val createdFrom: Long?,
        val tagId: String?,
        val sort: String,
    )
}

/**
 * In-memory order for the same [LibrarySort] values. The database remains the
 * source of order for the app; this mirrors it for tests and fakes.
 */
fun LibrarySort.comparator(): Comparator<Document> = when (this) {
    LibrarySort.RECENT -> compareByDescending { it.createdAt }
    LibrarySort.OLDEST -> compareBy { it.createdAt }
    LibrarySort.NAME_ASC -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.title }
    LibrarySort.NAME_DESC -> compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.title }
    LibrarySort.LARGEST -> compareByDescending { it.fileSize }
    LibrarySort.SMALLEST -> compareBy { it.fileSize }
}
