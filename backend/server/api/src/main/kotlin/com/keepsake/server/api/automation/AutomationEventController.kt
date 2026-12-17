package com.keepsake.server.api.automation

import com.keepsake.server.api.userId
import com.keepsake.server.domain.automation.AutomationService
import com.keepsake.server.domain.automation.listAudits
import com.keepsake.server.domain.automation.listExecutions
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/automation")
@Tag(name = "Automation")
class AutomationEventController(private val service: AutomationService) {
    @PostMapping("/events")
    fun publish(authentication: Authentication, @RequestBody request: PublishEventRequest): ResponseEntity<AcceptedResponse> {
        val accepted = service.publishEvent(authentication.userId(), request.toDomain(authentication.userId()))
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(AcceptedResponse(accepted))
    }

    @GetMapping("/executions")
    fun executions(authentication: Authentication, @RequestParam(defaultValue = "50") limit: Int) =
        service.listExecutions(authentication.userId(), limit.coerceIn(1, 100))

    @GetMapping("/audit")
    fun audit(authentication: Authentication, @RequestParam(defaultValue = "50") limit: Int) =
        service.listAudits(authentication.userId(), limit.coerceIn(1, 100))
}
