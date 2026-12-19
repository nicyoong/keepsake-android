package com.keepsake.domain.automation

/** Authorized user operations on rules, reminders, notifications and suggestions. */
class AutomationManager(
    private val store: AutomationStore,
    private val clock: () -> Long = { System.currentTimeMillis() },
) {
    suspend fun saveRule(accountId: String, rule: AutomationRule): Boolean =
        rule.accountId == accountId && runCatching { RuleValidator.requireValid(rule) }.isSuccess && store.saveRule(rule)
    suspend fun setRuleEnabled(accountId: String, ruleId: String, enabled: Boolean): AutomationRule? {
        val rule = store.rule(accountId, ruleId) ?: return null
        val updated = rule.copy(enabled = enabled, updatedAt = clock(), version = rule.version + 1)
        return if (store.saveRule(updated)) updated else null
    }
    suspend fun deleteRule(accountId: String, ruleId: String): Boolean = store.deleteRule(accountId, ruleId)
    private suspend fun updateReminder(
        accountId: String, reminderId: String, change: (AutomationReminder, Long) -> AutomationReminder,
    ): AutomationReminder? {
        val reminder = store.reminder(accountId, reminderId) ?: return null
        val updated = change(reminder, clock())
        store.saveReminder(updated)
        return updated
    }
    suspend fun completeReminder(accountId: String, reminderId: String) =
        updateReminder(accountId, reminderId) { reminder, now -> ReminderManager.complete(reminder, accountId, now) }
    suspend fun snoozeReminder(accountId: String, reminderId: String, until: Long) =
        updateReminder(accountId, reminderId) { reminder, now -> ReminderManager.snooze(reminder, accountId, until, now) }
    suspend fun dismissReminder(accountId: String, reminderId: String) =
        updateReminder(accountId, reminderId) { reminder, now -> ReminderManager.dismiss(reminder, accountId, now) }
    suspend fun reopenReminder(accountId: String, reminderId: String) =
        updateReminder(accountId, reminderId) { reminder, now -> ReminderManager.reopen(reminder, accountId, now) }
    private suspend fun updateNotification(
        accountId: String, notificationId: String, change: (AutomationNotification, Long) -> AutomationNotification,
    ): AutomationNotification? {
        val notification = store.notification(accountId, notificationId) ?: return null
        val updated = change(notification, clock())
        store.saveNotification(updated)
        return updated
    }
    suspend fun markNotificationRead(accountId: String, notificationId: String) =
        updateNotification(accountId, notificationId) { item, now -> item.markRead(now) }
    suspend fun dismissNotification(accountId: String, notificationId: String) =
        updateNotification(accountId, notificationId) { item, now -> item.dismiss(now) }
    suspend fun approveSuggestion(accountId: String, suggestionId: String): AutomationRule? {
        val suggestion = store.suggestion(accountId, suggestionId) ?: return null
        if (suggestion.status != SuggestionStatus.PENDING) return null
        val now = clock()
        val rule = AutomationSuggestionEngine.approve(suggestion, accountId, "rule:${suggestion.id}", now)
        if (!saveRule(accountId, rule)) return null
        store.saveSuggestion(suggestion.copy(status = SuggestionStatus.APPROVED, decidedAt = now))
        return rule
    }
    suspend fun dismissSuggestion(accountId: String, suggestionId: String): AutomationSuggestion? {
        val suggestion = store.suggestion(accountId, suggestionId) ?: return null
        val updated = AutomationSuggestionEngine.dismiss(suggestion, accountId, clock())
        store.saveSuggestion(updated)
        return updated
    }
}
