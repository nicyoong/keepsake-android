package com.keepsake.server.persistence.automation

import com.keepsake.server.domain.automation.AutomationRule
import com.keepsake.server.domain.automation.ExecutionRecord
import com.keepsake.server.domain.automation.RuleAction
import com.keepsake.server.domain.automation.RuleTrigger
import com.keepsake.server.domain.automation.WorkflowState
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
class AutomationRuleJdbcStoreTest {
    private val store = AutomationRuleJdbcStore(AutomationDbFixture.jdbc)

    @Test
    fun `rules update by owner and executions reject duplicate ids`() {
        val account = AutomationDbFixture.account()
        val other = AutomationDbFixture.account()
        val rule = AutomationRule("r-${account}", account.toString(), "Rule", trigger = RuleTrigger.DOCUMENT_IMPORTED,
            conditions = emptyList(), actions = listOf(RuleAction.MarkForReview("check")), createdAt = 10L)
        store.saveRule(rule)
        assertThat(store.rule(other.toString(), rule.id)).isNull()
        assertThat(store.saveRule(rule.copy(enabled = false, updatedAt = 20L, version = 2)).enabled).isFalse()
        assertThat(store.rules(account.toString()).single().version).isEqualTo(2)
        val execution = ExecutionRecord("ex-1", account.toString(), "e1", rule.id, state = WorkflowState.PENDING)
        assertThat(store.insertExecution(execution)).isTrue()
        assertThat(store.insertExecution(execution)).isFalse()
        assertThat(store.updateExecution(execution.copy(state = WorkflowState.COMPLETED))).isTrue()
        assertThat(store.execution(account.toString(), "ex-1")?.state).isEqualTo(WorkflowState.COMPLETED)
        assertThat(store.executions(account.toString(), 5)).hasSize(1)
        assertThat(store.deleteRule(account.toString(), rule.id)).isTrue()
        assertThat(store.deleteRule(account.toString(), rule.id)).isFalse()
    }
}
