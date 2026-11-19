package com.keepsake.domain.model

/** One queued local change waiting to replicate to the optional server vault. */
data class OutboxOperation(
    val id: String,
    val entityType: String,
    val entityId: String,
    val operationType: String,
    val attemptCount: Int = 0,
    val lastError: String? = null,
    val createdAt: Long = 0L,
)
