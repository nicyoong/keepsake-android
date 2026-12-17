package com.keepsake.server.domain.automation

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.NotFoundException
import java.util.UUID

fun AutomationService.createRule(accountId: UUID, rule: AutomationRule): AutomationRule {
    val owner = accountId.toString()
    val now = clock()
    val created = rule.copy(accountId = owner, id = "rule:${UUID.randomUUID()}", createdAt = now, updatedAt = now)
    try { AutomationRuleValidator.requireValid(created) } catch (error: IllegalArgumentException) {
        throw BadRequestException("VALIDATION_FAILED", error.message ?: "Rule is invalid")
    }
    return repository.saveRule(created)
}

fun AutomationService.createRuleFromTemplate(accountId: UUID, template: String): AutomationRule = try {
    val built = AutomationTemplates.build(template, accountId.toString(), clock())
    createRule(accountId, built.copy(id = "${built.id}:${UUID.randomUUID()}"))
} catch (_: IllegalArgumentException) {
    throw BadRequestException("VALIDATION_FAILED", "Unknown automation template")
}

fun AutomationService.listRules(accountId: UUID) = repository.rules(accountId.toString())

fun AutomationService.setRuleEnabled(accountId: UUID, ruleId: String, enabled: Boolean): AutomationRule {
    val current = repository.rule(accountId.toString(), ruleId) ?: throw NotFoundException("RULE_NOT_FOUND", "Rule not found")
    return repository.saveRule(current.copy(enabled = enabled, updatedAt = clock(), version = current.version + 1))
}

fun AutomationService.deleteRule(accountId: UUID, ruleId: String): Boolean {
    if (!repository.deleteRule(accountId.toString(), ruleId)) throw NotFoundException("RULE_NOT_FOUND", "Rule not found")
    return true
}
