package com.keepsake.domain.automation

import org.junit.Assert.assertTrue
import org.junit.Test

class RuleActionValidatorTest {
    private fun errors(action: RuleAction): List<String> = buildList { RuleActionValidator.validate(action, this) }

    @Test
    fun `reminder offsets and hours are validated`() {
        assertTrue(errors(RuleAction.CreateReminder(listOf(7, 7), 24)).isNotEmpty())
        assertTrue(errors(RuleAction.CreateReminder(listOf(3), 9, "x".repeat(301))).isNotEmpty())
        assertTrue(errors(RuleAction.ScheduleNotification(emptyList(), 9)).isNotEmpty())
        assertTrue(errors(RuleAction.CreateReminder(listOf(7, 1), 9)).isEmpty())
    }

    @Test
    fun `task review and notification actions require valid text`() {
        assertTrue(errors(RuleAction.CreateFollowUpTask("Call", 400)).isNotEmpty())
        assertTrue(errors(RuleAction.MarkForReview("")).isNotEmpty())
        assertTrue(errors(RuleAction.UpdateWorkflowState("x".repeat(61))).isNotEmpty())
        assertTrue(errors(RuleAction.CreateInboxItem(" ")).isNotEmpty())
        assertTrue(errors(RuleAction.SendInAppNotification("Review")).isEmpty())
    }
}
