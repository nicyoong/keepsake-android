package com.keepsake.server.app

import com.keepsake.server.domain.storage.StorageMaintenance
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

/**
 * Periodic cleanup of expired sessions and retry of interrupted finalization. Each run
 * is idempotent, and a failure is logged without stopping the schedule.
 */
@Component
class StorageCleanupJob(private val maintenance: StorageMaintenance) {

    private val log = LoggerFactory.getLogger(StorageCleanupJob::class.java)

    @Scheduled(
        initialDelayString = "\${keepsake.storage.cleanup-initial-delay-ms:60000}",
        fixedDelayString = "\${keepsake.storage.cleanup-interval-ms:3600000}",
    )
    fun run() {
        val result = runCatching { maintenance.run() }
        result.onSuccess {
            log.info(
                "storage cleanup expiredSessions={} reconciled={} failed={} expiredDownloads={}",
                it.expiredSessions, it.reconciledSessions, it.failedReconciliations, it.expiredDownloads,
            )
        }.onFailure {
            log.warn("storage cleanup failed type={}", it.javaClass.simpleName)
        }
    }
}
