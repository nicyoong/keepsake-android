package com.keepsake.server.api.automation

import com.keepsake.server.api.userId
import com.keepsake.server.domain.automation.AutomationService
import com.keepsake.server.domain.automation.approveSuggestion
import com.keepsake.server.domain.automation.createRuleFromTemplate
import com.keepsake.server.domain.automation.deleteRule
import com.keepsake.server.domain.automation.dismissSuggestion
import com.keepsake.server.domain.automation.listRules
import com.keepsake.server.domain.automation.listSuggestions
import com.keepsake.server.domain.automation.setRuleEnabled
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/automation")
@Tag(name = "Automation")
class AutomationRuleController(private val service: AutomationService) {
    @GetMapping("/rules")
    fun rules(authentication: Authentication) = service.listRules(authentication.userId()).map(RuleResponse::from)

    @PostMapping("/rules")
    fun createFromTemplate(authentication: Authentication, @RequestBody request: CreateRuleRequest): ResponseEntity<RuleResponse> =
        ResponseEntity.status(HttpStatus.CREATED)
            .body(RuleResponse.from(service.createRuleFromTemplate(authentication.userId(), request.template)))

    @PatchMapping("/rules/{id}/enabled")
    fun setEnabled(authentication: Authentication, @PathVariable id: String, @RequestBody request: EnabledRequest) =
        RuleResponse.from(service.setRuleEnabled(authentication.userId(), id, request.enabled))

    @DeleteMapping("/rules/{id}")
    fun delete(authentication: Authentication, @PathVariable id: String): ResponseEntity<Void> {
        service.deleteRule(authentication.userId(), id)
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/suggestions")
    fun suggestions(authentication: Authentication) = service.listSuggestions(authentication.userId())

    @PostMapping("/suggestions/{id}/approve")
    fun approve(authentication: Authentication, @PathVariable id: String) =
        RuleResponse.from(service.approveSuggestion(authentication.userId(), id))

    @PostMapping("/suggestions/{id}/dismiss")
    fun dismiss(authentication: Authentication, @PathVariable id: String) =
        service.dismissSuggestion(authentication.userId(), id)
}
