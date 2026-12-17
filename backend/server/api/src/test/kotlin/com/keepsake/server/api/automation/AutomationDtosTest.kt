package com.keepsake.server.api.automation

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.domain.automation.AutomationRule
import com.keepsake.server.domain.automation.RuleAction
import com.keepsake.server.domain.automation.RuleCondition
import com.keepsake.server.domain.automation.RuleTrigger
import java.util.UUID
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class AutomationDtosTest {
    @Test
    fun `request maps to owned event and rejects unknown type`() {
        val account = UUID.randomUUID()
        val event = PublishEventRequest(type = "DOCUMENT_IMPORTED", aggregateId = "d1", occurredAt = 10L).toDomain(account)
        assertThat(event.accountId).isEqualTo(account.toString())
        assertThat(event.id).isNotBlank()
        assertThatThrownBy { PublishEventRequest(type = "UNKNOWN", aggregateId = "d1", occurredAt = 10L).toDomain(account) }
            .isInstanceOf(BadRequestException::class.java)
    }

    @Test
    fun `rule response exposes action names and execution settings`() {
        val rule = AutomationRule("r1", "acct", "Rule", trigger = RuleTrigger.FIELD_CONFIRMED,
            conditions = listOf(RuleCondition.CategoryIs("INVOICE")),
            actions = listOf(RuleAction.MarkForReview("check")), createdAt = 10L)
        val response = RuleResponse.from(rule)
        assertThat(response.actions).containsExactly("MarkForReview")
        assertThat(response.conditionCount).isEqualTo(1)
        assertThat(response.trigger).isEqualTo("FIELD_CONFIRMED")
    }
}
