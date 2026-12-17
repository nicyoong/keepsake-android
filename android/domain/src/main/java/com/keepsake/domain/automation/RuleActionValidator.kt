package com.keepsake.domain.automation

/** Validates safe action definitions and reminder schedules. */
object RuleActionValidator {
    const val MAX_ACTIONS = 10
    const val MAX_OFFSETS = 8

    fun validate(action: RuleAction, errors: MutableList<String>) {
        when (action) {
            is RuleAction.CreateReminder -> {
                validateOffsets(action.leadDays, action.hour, errors); validateText(action.title, "Reminder title", errors)
            }
            is RuleAction.ScheduleNotification -> {
                validateOffsets(action.leadDays, action.hour, errors); validateText(action.title, "Notification title", errors)
            }
            is RuleAction.CreateInboxItem -> { validateTitle(action.title, "Inbox", errors); validateText(action.body, "Inbox body", errors) }
            is RuleAction.CreateFollowUpTask -> {
                validateTitle(action.title, "Task", errors)
                if (action.leadDays !in 0..365) errors.add("Task lead days are invalid")
            }
            is RuleAction.MarkForReview -> if (action.reason.isBlank() || action.reason.length > 300) errors.add("Review reason is invalid")
            is RuleAction.UpdateWorkflowState -> if (action.state.isBlank() || action.state.length > 60) errors.add("Workflow state is invalid")
            is RuleAction.SendInAppNotification -> {
                validateTitle(action.title, "Notification", errors); validateText(action.body, "Notification body", errors)
            }
        }
    }

    private fun validateOffsets(offsets: List<Int>, hour: Int, errors: MutableList<String>) {
        if (offsets.isEmpty() || offsets.size > MAX_OFFSETS) errors.add("Reminder offsets must be bounded")
        if (offsets.any { it !in 0..3650 } || offsets.distinct().size != offsets.size) errors.add("Reminder offsets are invalid")
        if (hour !in 0..23) errors.add("Notification hour must be between 0 and 23")
    }

    private fun validateTitle(value: String, label: String, errors: MutableList<String>) {
        if (value.isBlank() || value.length > 200) errors.add("$label title is invalid")
    }

    private fun validateText(value: String?, label: String, errors: MutableList<String>) {
        if (value != null && value.length > 300) errors.add("$label is too long")
    }
}
