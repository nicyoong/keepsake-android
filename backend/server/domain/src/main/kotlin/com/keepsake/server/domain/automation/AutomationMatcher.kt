package com.keepsake.server.domain.automation

import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class DocumentFacts(
    val accountId: String, val documentId: String, val category: String = "UNKNOWN",
    val documentStatus: String = "ACTIVE", val fieldTypes: Set<String> = emptySet(),
    val confirmedFieldTypes: Set<String> = emptySet(), val dates: Map<String, LocalDate> = emptyMap(),
    val confirmedDates: Set<String> = emptySet(), val properties: Map<String, String> = emptyMap(),
)

data class RuleMatch(val rule: AutomationRule, val event: DomainEvent, val facts: DocumentFacts)

/** Deterministic matching scoped to the event owner. */
object AutomationMatcher {
    fun matches(event: DomainEvent, facts: DocumentFacts, rules: List<AutomationRule>, today: LocalDate): List<RuleMatch> {
        if (event.accountId != facts.accountId) return emptyList()
        if (event.aggregateType == "document" && event.aggregateId != facts.documentId) return emptyList()
        return rules.filter { it.accountId == event.accountId && it.enabled }
            .filter { trigger(it.trigger, event.type) }
            .filter { rule -> rule.conditions.all { evaluate(it, rule, facts, today) } }
            .map { RuleMatch(it, event, facts) }
    }

    fun trigger(trigger: RuleTrigger, type: EventType): Boolean = when (trigger) {
        RuleTrigger.DOCUMENT_IMPORTED -> type == EventType.DOCUMENT_IMPORTED
        RuleTrigger.FIELD_CONFIRMED -> type in setOf(EventType.EXTRACTED_FIELD_CONFIRMED, EventType.EXTRACTED_FIELD_UPDATED)
        RuleTrigger.TIMELINE_EVENT_CREATED -> type == EventType.TIMELINE_EVENT_CREATED
        RuleTrigger.SCHEDULED_DATE_REACHED -> type == EventType.SCHEDULED_DATE_REACHED
        RuleTrigger.DOCUMENT_UPDATED -> type in setOf(
            EventType.DOCUMENT_CLASSIFIED, EventType.DOCUMENT_PROCESSED,
            EventType.DOCUMENT_EXPIRATION_DETECTED, EventType.DOCUMENT_VERSION_CREATED,
            EventType.TIMELINE_EVENT_UPDATED, EventType.EXTRACTED_FIELD_UPDATED,
        )
        RuleTrigger.RELATIONSHIP_CONFIRMED -> type == EventType.ENTITY_RELATIONSHIP_CONFIRMED
    }

    fun evaluate(node: RuleCondition, rule: AutomationRule, facts: DocumentFacts, today: LocalDate): Boolean = when (node) {
        is RuleCondition.CategoryIs -> facts.category.equals(node.category, ignoreCase = true)
        is RuleCondition.FieldTypeIs -> node.fieldName in facts.fieldTypes && (!node.confirmedOnly || node.fieldName in facts.confirmedFieldTypes)
        is RuleCondition.DateWithinDays -> {
            val date = facts.dates[node.fieldName]
            val trusted = node.fieldName in facts.confirmedDates || rule.execution.allowUncertain
            val days = date?.let { ChronoUnit.DAYS.between(today, it) }
            date != null && trusted && days != null && days >= node.minDays && days <= node.maxDays
        }
        is RuleCondition.DocumentStatusIs -> facts.documentStatus.equals(node.status, ignoreCase = true)
        is RuleCondition.PropertyEquals -> facts.properties[node.key] == node.value
        is RuleCondition.AllOf -> node.conditions.all { evaluate(it, rule, facts, today) }
        is RuleCondition.AnyOf -> node.conditions.any { evaluate(it, rule, facts, today) }
        is RuleCondition.Not -> !evaluate(node.condition, rule, facts, today)
    }
}
