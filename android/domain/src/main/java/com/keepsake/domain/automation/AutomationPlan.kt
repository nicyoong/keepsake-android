package com.keepsake.domain.automation

data class AutomationPlan(
    val createReminders: List<AutomationReminder>,
    val cancelReminders: List<AutomationReminder>,
    val createNotifications: List<AutomationNotification>,
    val suppressNotifications: List<AutomationNotification>,
    val auditMessages: List<String>,
    val requiresReview: Boolean,
)
