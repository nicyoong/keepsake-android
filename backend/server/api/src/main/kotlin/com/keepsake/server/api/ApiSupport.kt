package com.keepsake.server.api

import com.keepsake.server.common.PageResult
import com.keepsake.server.common.UnauthorizedException
import java.util.UUID
import org.springframework.security.core.Authentication

/** One page of a list response. [page] is zero based. */
data class PageResponse<T>(
    val items: List<T>,
    val page: Int,
    val size: Int,
    val total: Long,
    val hasNext: Boolean,
) {
    companion object {
        fun <T, R> from(result: PageResult<T>, mapper: (T) -> R): PageResponse<R> = PageResponse(
            items = result.items.map(mapper),
            page = result.page,
            size = result.size,
            total = result.total,
            hasNext = result.hasNext,
        )
    }
}

/**
 * The authenticated account id. It comes from the signed token subject, never from a
 * request field, so a client cannot ask for another account's data.
 */
fun Authentication.userId(): UUID =
    try {
        UUID.fromString(name)
    } catch (_: IllegalArgumentException) {
        throw UnauthorizedException("UNAUTHORIZED", "Authentication is required")
    }
