package com.keepsake.server.persistence.automation

import com.keepsake.server.domain.automation.AuditRecord
import com.keepsake.server.domain.automation.AutomationRepository
import com.keepsake.server.domain.automation.AutomationRule
import com.keepsake.server.domain.automation.DomainEvent
import com.keepsake.server.domain.automation.ExecutionRecord
import com.keepsake.server.domain.automation.NotificationRecord
import com.keepsake.server.domain.automation.PendingEvent
import com.keepsake.server.domain.automation.ReminderRecord
import com.keepsake.server.domain.automation.SuggestionRecord
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Component

@Component
class JdbcAutomationRepository(jdbc: JdbcTemplate) : AutomationRepository {
    private val events = AutomationEventJdbcStore(jdbc)
    private val rules = AutomationRuleJdbcStore(jdbc)
    private val reminders = AutomationReminderJdbcStore(jdbc)
    private val suggestions = AutomationSuggestionAuditJdbcStore(jdbc)
    override fun enqueueEvent(event: DomainEvent) = events.enqueueEvent(event)
    override fun pendingEvents(now: Long, limit: Int): List<PendingEvent> = events.pendingEvents(now, limit)
    override fun markEventProcessed(accountId: String, eventId: String, now: Long) = events.markEventProcessed(accountId, eventId, now)
    override fun markEventRetry(accountId: String, eventId: String, nextAttemptAt: Long?, deadLetter: Boolean, now: Long) = events.markEventRetry(accountId, eventId, nextAttemptAt, deadLetter, now)
    override fun rules(accountId: String): List<AutomationRule> = rules.rules(accountId)
    override fun rule(accountId: String, id: String): AutomationRule? = rules.rule(accountId, id)
    override fun saveRule(rule: AutomationRule): AutomationRule = rules.saveRule(rule)
    override fun deleteRule(accountId: String, id: String) = rules.deleteRule(accountId, id)
    override fun insertExecution(execution: ExecutionRecord) = rules.insertExecution(execution)
    override fun execution(accountId: String, id: String): ExecutionRecord? = rules.execution(accountId, id)
    override fun updateExecution(execution: ExecutionRecord) = rules.updateExecution(execution)
    override fun executions(accountId: String, limit: Int): List<ExecutionRecord> = rules.executions(accountId, limit)
    override fun reminders(accountId: String): List<ReminderRecord> = reminders.reminders(accountId)
    override fun reminder(accountId: String, id: String): ReminderRecord? = reminders.reminder(accountId, id)
    override fun saveReminder(reminder: ReminderRecord): ReminderRecord = reminders.saveReminder(reminder)
    override fun notifications(accountId: String): List<NotificationRecord> = reminders.notifications(accountId)
    override fun notify(accountId: String, id: String): NotificationRecord? = reminders.notify(accountId, id)
    override fun saveNotification(notification: NotificationRecord): NotificationRecord = reminders.saveNotification(notification)
    override fun suggestions(accountId: String): List<SuggestionRecord> = suggestions.suggestions(accountId)
    override fun suggestion(accountId: String, id: String): SuggestionRecord? = suggestions.suggestion(accountId, id)
    override fun saveSuggestion(suggestion: SuggestionRecord): SuggestionRecord = suggestions.saveSuggestion(suggestion)
    override fun appendAudit(record: AuditRecord) = suggestions.appendAudit(record)
    override fun audits(accountId: String, limit: Int): List<AuditRecord> = suggestions.audits(accountId, limit)
    override fun documentOwned(accountId: String, documentId: String) = events.documentOwned(accountId, documentId)
    override fun accountsWithDueNotifications(now: Long): List<String> = events.accountsWithDueNotifications(now)
}
