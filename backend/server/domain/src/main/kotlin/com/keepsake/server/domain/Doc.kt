package com.keepsake.server.domain

/**
 * Domain model for a document. This is the shared source of truth;
 * persistence and API modules map to it.
 */
data class Doc(
    val id: String,
    val userId: String,
    val contentHash: String,
    val name: String,
    val type: String,
    val state: String = "queued",
)
