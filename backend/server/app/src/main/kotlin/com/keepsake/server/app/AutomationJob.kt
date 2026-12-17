package com.keepsake.server.app

import com.keepsake.server.domain.automation.AutomationService
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

@Component
class AutomationJob(private val service: AutomationService) {
    private val log = LoggerFactory.getLogger(AutomationJob::class.java)

    @Scheduled(
        initialDelayString = "\${keepsake.automation.job-initial-delay-ms:30000}",
        fixedDelayString = "\${keepsake.automation.job-interval-ms:60000}",
    )
    fun run() {
        runCatching {
            val processed = service.processPending()
            val dispatched = service.dispatchDueNotifications()
            processed to dispatched
        }.onSuccess { (processed, dispatched) ->
            log.info("automation job processed={} dispatched={}", processed, dispatched)
        }.onFailure {
            log.warn("automation job failed type={}", it.javaClass.simpleName)
        }
    }
}
