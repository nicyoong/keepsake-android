package com.keepsake.domain.automation

import java.time.LocalDate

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

internal fun scheduleTriggers(
    dateField: Pair<String, LocalDate>?, facts: DocumentFacts, offsets: List<Int>, hour: Int,
    zone: String, now: Long,
): List<PlannedTrigger>? {
    if (dateField == null) return null
    val date = facts.dates[dateField.first] ?: return null
    return ScheduleCalculator.reminderOffsets(date, offsets, hour, zone, now)
}

internal fun reminderRecord(
    facts: DocumentFacts, rule: AutomationRule, id: String, trigger: PlannedTrigger,
    title: String?, priority: ReminderPriority, now: Long,
) = AutomationReminder(
    id = id, accountId = facts.accountId, title = title ?: rule.name, description = rule.description,
    dueAt = trigger.atEpochMs, dueDate = trigger.localDate, scheduleKey = trigger.idempotencyKey,
    priority = priority, documentId = facts.documentId, ruleId = rule.id, createdAt = now,
)

internal fun scheduledNotificationRecord(
    facts: DocumentFacts, rule: AutomationRule, id: String, trigger: PlannedTrigger, title: String, now: Long,
) = AutomationNotification(
    id = id, accountId = facts.accountId, title = title, body = "Review ${rule.name.lowercase()}",
    category = "AUTOMATION", status = NotificationStatus.SCHEDULED, channel = NotificationChannel.ANDROID,
    deepLinkType = "document", deepLinkId = facts.documentId, documentId = facts.documentId,
    dedupeKey = id, createdAt = now, scheduledAt = trigger.atEpochMs,
)

internal fun immediateNotificationRecord(
    facts: DocumentFacts, id: String, title: String, body: String,
    category: String, priority: NotificationPriority, now: Long,
) = AutomationNotification(
    id = id, accountId = facts.accountId, title = title, body = body, category = category,
    priority = priority, channel = NotificationChannel.IN_APP, status = NotificationStatus.DELIVERED,
    deepLinkType = "document", deepLinkId = facts.documentId, documentId = facts.documentId,
    dedupeKey = id, createdAt = now, scheduledAt = now, dispatchedAt = now, deliveredAt = now, attempts = 1,
)
