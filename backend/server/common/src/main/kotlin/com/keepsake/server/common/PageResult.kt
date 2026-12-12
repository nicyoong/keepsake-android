package com.keepsake.server.common

/** One page of a list response. [page] is zero based. */
data class PageResult<T>(
    val items: List<T>,
    val page: Int,
    val size: Int,
    val total: Long,
) {
    init {
        require(page >= 0) { "page must not be negative" }
        require(size in 1..100) { "size must be between 1 and 100" }
    }

    val hasNext: Boolean get() = (page.toLong() + 1) * size < total
}
