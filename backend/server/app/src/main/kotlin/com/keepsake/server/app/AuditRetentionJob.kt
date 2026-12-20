package com.keepsake.server.app

import com.keepsake.server.persistence.security.JdbcSecurityAuditRepository
import java.time.Clock
import java.time.Duration
import java.time.Instant
import org.springframework.beans.factory.annotation.Value
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

/** Purges audit rows older than the configured retention period. */
@Component
class AuditRetentionJob(
    private val audit: JdbcSecurityAuditRepository,
    private val clock: Clock,
    @Value("\${keepsake.audit.retention-days:365}") private val retentionDays: Long,
) {
    @Scheduled(cron = "\${keepsake.audit.retention-cron:0 15 3 * * *}")
    fun purgeExpired() {
        audit.purgeBefore(Instant.now(clock).minus(Duration.ofDays(retentionDays)))
    }
}
