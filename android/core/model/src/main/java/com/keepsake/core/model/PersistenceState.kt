package com.keepsake.core.model

import kotlinx.serialization.Serializable

/**
 * Local replication state of a record that may eventually reach the server.
 * The enum name is the value stored in the database, so names are stable codes.
 */
@Serializable
enum class SyncStatus {
    LOCAL, PENDING, SYNCED, CONFLICT, FAILED
}

/** Kinds of background work the processing pipeline will schedule. */
@Serializable
enum class ProcessingJobType {
    PARSE, EXTRACT, EMBED, INDEX, THUMBNAIL, SYNC
}

/** Lifecycle of one background processing job. */
@Serializable
enum class ProcessingJobStatus {
    QUEUED, RUNNING, SUCCEEDED, FAILED, CANCELLED;

    val isTerminal: Boolean
        get() = this == SUCCEEDED || this == FAILED || this == CANCELLED
}

/** Lifecycle of one queued outbox operation. */
@Serializable
enum class SyncOperationStatus {
    PENDING, IN_FLIGHT, FAILED, COMPLETED;

    val isTerminal: Boolean
        get() = this == COMPLETED
}
