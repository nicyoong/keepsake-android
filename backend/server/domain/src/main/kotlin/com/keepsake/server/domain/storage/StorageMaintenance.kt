package com.keepsake.server.domain.storage

import java.time.Instant

data class CleanupReport(
    val expiredSessions: Int,
    val reconciledSessions: Int,
    val failedReconciliations: Int,
    val expiredDownloads: Int,
)

