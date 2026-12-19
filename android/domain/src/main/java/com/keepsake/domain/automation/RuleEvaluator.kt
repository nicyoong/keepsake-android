package com.keepsake.domain.automation

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Deterministic typed condition and trigger evaluation without executable expressions. */
class RuleEvaluator {

    fun triggerMatches(trigger: RuleTrigger, type: DomainEventType): Boolean = when (trigger) {
        RuleTrigger.DOCUMENT_IMPORTED -> type == DomainEventType.DOCUMENT_IMPORTED
        RuleTrigger.FIELD_CONFIRMED -> type in setOf(DomainEventType.EXTRACTED_FIELD_CONFIRMED, DomainEventType.EXTRACTED_FIELD_UPDATED)
        RuleTrigger.TIMELINE_EVENT_CREATED -> type == DomainEventType.TIMELINE_EVENT_CREATED
        RuleTrigger.SCHEDULED_DATE_REACHED -> type == DomainEventType.SCHEDULED_DATE_REACHED
        RuleTrigger.DOCUMENT_UPDATED -> type in setOf(
            DomainEventType.DOCUMENT_CLASSIFIED, DomainEventType.DOCUMENT_PROCESSED,
            DomainEventType.DOCUMENT_EXPIRATION_DETECTED, DomainEventType.DOCUMENT_VERSION_CREATED,
            DomainEventType.TIMELINE_EVENT_UPDATED, DomainEventType.EXTRACTED_FIELD_UPDATED,
        )
        RuleTrigger.RELATIONSHIP_CONFIRMED -> type == DomainEventType.ENTITY_RELATIONSHIP_CONFIRMED
    }

    fun evaluate(condition: RuleCondition, rule: AutomationRule, facts: DocumentFacts, today: LocalDate): Boolean = when (condition) {
        is RuleCondition.CategoryIs -> facts.category.equals(condition.category, ignoreCase = true)
        is RuleCondition.FieldTypeIs -> condition.fieldName in facts.fieldTypes &&
            (!condition.confirmedOnly || condition.fieldName in facts.confirmedFieldTypes)
        is RuleCondition.DateWithinDays -> {
            val date = facts.dates[condition.fieldName]
            val trusted = condition.fieldName in facts.confirmedDates || rule.execution.allowUncertain
            val days = date?.let { ChronoUnit.DAYS.between(today, it) }
            date != null && trusted && days != null && days >= condition.minDays && days <= condition.maxDays
        }
        is RuleCondition.EntityMatches -> condition.entityId in facts.entityIds
        is RuleCondition.DocumentStatusIs -> facts.documentStatus.equals(condition.status, ignoreCase = true)
        is RuleCondition.PropertyEquals -> facts.properties[condition.key] == condition.value
        is RuleCondition.AllOf -> condition.conditions.all { evaluate(it, rule, facts, today) }
        is RuleCondition.AnyOf -> condition.conditions.any { evaluate(it, rule, facts, today) }
        is RuleCondition.Not -> !evaluate(condition.condition, rule, facts, today)
    }
}
