package com.keepsake.server.domain.automation

import java.time.LocalDate
import java.time.ZoneId

data class AutomationPlan(
    val createReminders: List<ReminderRecord>, val cancelReminders: List<ReminderRecord>,
    val createNotifications: List<NotificationRecord>, val suppressNotifications: List<NotificationRecord>,
    val audits: List<String>, val requiresReview: Boolean,
)

internal fun RuleMatch.confirmedDateField(): Pair<String, LocalDate>? {
    val candidates = (rule.conditions.flatMap { fieldsOf(it) } + listOfNotNull(event.payload["fieldName"])).distinct()
    val field = candidates.firstOrNull { it in facts.confirmedDates && it in facts.dates } ?: return null
    return field to facts.dates.getValue(field)
}

private fun fieldsOf(condition: RuleCondition): List<String> = when (condition) {
    is RuleCondition.FieldTypeIs -> listOf(condition.fieldName)
    is RuleCondition.DateWithinDays -> listOf(condition.fieldName)
    is RuleCondition.AllOf -> condition.conditions.flatMap { fieldsOf(it) }
    is RuleCondition.AnyOf -> condition.conditions.flatMap { fieldsOf(it) }
    is RuleCondition.Not -> fieldsOf(condition.condition)
    else -> emptyList()
}

internal fun triggersFor(
    dateField: Pair<String, LocalDate>?, facts: DocumentFacts, offsets: List<Int>, hour: Int,
    zone: String, now: Long,
): List<PlannedTrigger>? {
    if (dateField == null) return null
    val date = facts.dates[dateField.first] ?: return null
    return AutomationSchedule.reminderOffsets(date, offsets, hour, zone, now)
}

internal fun reminderFor(
    facts: DocumentFacts, rule: AutomationRule, id: String, trigger: PlannedTrigger,
    title: String?, now: Long,
) = ReminderRecord(
    id = id, accountId = facts.accountId, title = title ?: rule.name, description = rule.description,
    dueAt = trigger.atEpochMs, dueDate = trigger.localDate, documentId = facts.documentId,
    ruleId = rule.id, originExecutionId = "exec:${rule.id}", scheduleKey = trigger.idempotencyKey, createdAt = now,
)

internal fun notificationFor(
    facts: DocumentFacts, id: String, title: String, body: String, category: String,
    status: NotificationStatus, scheduledAt: Long, now: Long, channel: String = "IN_APP",
) = NotificationRecord(
    id = id, accountId = facts.accountId, title = title, body = body, category = category,
    channel = channel, status = status, deepLinkId = facts.documentId, documentId = facts.documentId,
    dedupeKey = id, createdAt = now, scheduledAt = scheduledAt,
    deliveredAt = if (status == NotificationStatus.DELIVERED) now else null, attempts = if (status == NotificationStatus.DELIVERED) 1 else 0,
)

internal fun defaultZone(rule: AutomationRule, accountZone: ZoneId): String = rule.execution.timezone ?: accountZone.id
