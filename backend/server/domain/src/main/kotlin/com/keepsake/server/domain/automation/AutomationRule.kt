package com.keepsake.server.domain.automation

import kotlinx.serialization.Serializable

@Serializable
enum class RuleTrigger {
    DOCUMENT_IMPORTED, FIELD_CONFIRMED, TIMELINE_EVENT_CREATED,
    SCHEDULED_DATE_REACHED, DOCUMENT_UPDATED, RELATIONSHIP_CONFIRMED,
}

@Serializable
sealed interface RuleCondition {
    @Serializable data class CategoryIs(val category: String) : RuleCondition
    @Serializable data class FieldTypeIs(val fieldName: String, val confirmedOnly: Boolean = true) : RuleCondition
    @Serializable data class DateWithinDays(val fieldName: String, val minDays: Int = 0, val maxDays: Int = 365) : RuleCondition
    @Serializable data class DocumentStatusIs(val status: String) : RuleCondition
    @Serializable data class PropertyEquals(val key: String, val value: String) : RuleCondition
    @Serializable data class AllOf(val conditions: List<RuleCondition>) : RuleCondition
    @Serializable data class AnyOf(val conditions: List<RuleCondition>) : RuleCondition
    @Serializable data class Not(val condition: RuleCondition) : RuleCondition
}

@Serializable
sealed interface RuleAction {
    @Serializable data class CreateReminder(
        val leadDays: List<Int> = listOf(30, 7, 1), val hour: Int = 9, val title: String? = null,
    ) : RuleAction
    @Serializable data class ScheduleNotification(
        val leadDays: List<Int> = listOf(7, 1), val hour: Int = 9, val title: String? = null,
    ) : RuleAction
    @Serializable data class CreateInboxItem(val title: String, val body: String? = null) : RuleAction
    @Serializable data class CreateFollowUpTask(val title: String, val leadDays: Int = 7) : RuleAction
    @Serializable data class MarkForReview(val reason: String) : RuleAction
    @Serializable data class SendInAppNotification(val title: String, val body: String? = null) : RuleAction
    @Serializable data class UpdateWorkflowState(val state: String) : RuleAction
}

@Serializable
data class RuleExecution(
    val timezone: String? = null, val maxAttempts: Int = 3, val allowUncertain: Boolean = false,
)

@Serializable
data class AutomationRule(
    val id: String, val accountId: String, val name: String, val description: String = "",
    val enabled: Boolean = true, val trigger: RuleTrigger, val conditions: List<RuleCondition>,
    val actions: List<RuleAction>, val execution: RuleExecution = RuleExecution(),
    val createdAt: Long, val updatedAt: Long = createdAt, val version: Int = 1,
) {
    init {
        require(id.isNotBlank() && accountId.isNotBlank() && name.isNotBlank()) { "rule identity is required" }
        require(createdAt >= 0 && updatedAt >= createdAt && version >= 1) { "rule time or version is invalid" }
    }
}
