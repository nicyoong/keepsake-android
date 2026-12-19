package com.keepsake.server.api.automation

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.domain.automation.AutomationRule
import com.keepsake.server.domain.automation.DomainEvent
import com.keepsake.server.domain.automation.EventType
import java.util.UUID

data class PublishEventRequest(
    val id: String? = null, val type: String, val aggregateType: String = "document",
    val aggregateId: String, val occurredAt: Long, val payload: Map<String, String> = emptyMap(),
) {
    fun toDomain(accountId: UUID): DomainEvent {
        val eventType = runCatching { EventType.valueOf(type) }.getOrNull()
            ?: throw BadRequestException("VALIDATION_FAILED", "Unknown event type")
        return try {
            DomainEvent(id ?: UUID.randomUUID().toString(), accountId.toString(), eventType, aggregateType, aggregateId, occurredAt, payload = payload)
        } catch (error: IllegalArgumentException) {
            throw BadRequestException("VALIDATION_FAILED", error.message ?: "Event is invalid")
        }
    }
}

data class CreateRuleRequest(val template: String)
data class EnabledRequest(val enabled: Boolean)
data class SnoozeRequest(val until: Long)
data class AcceptedResponse(val accepted: Boolean)

data class RuleResponse(
    val id: String, val name: String, val description: String, val enabled: Boolean,
    val trigger: String, val conditionCount: Int, val actions: List<String>,
    val timezone: String?, val maxAttempts: Int, val version: Int, val createdAt: Long, val updatedAt: Long,
) {
    companion object {
        fun from(rule: AutomationRule) = RuleResponse(
            rule.id, rule.name, rule.description, rule.enabled, rule.trigger.name,
            rule.conditions.size, rule.actions.map { it.javaClass.simpleName },
            rule.execution.timezone, rule.execution.maxAttempts, rule.version, rule.createdAt, rule.updatedAt,
        )
    }
}
