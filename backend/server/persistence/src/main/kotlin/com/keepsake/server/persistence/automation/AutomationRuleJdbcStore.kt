package com.keepsake.server.persistence.automation

import com.keepsake.server.domain.automation.AutomationRule
import com.keepsake.server.domain.automation.ExecutionRecord
import java.util.UUID
import kotlinx.serialization.encodeToString
import org.springframework.jdbc.core.JdbcTemplate

class AutomationRuleJdbcStore(private val jdbc: JdbcTemplate) {
    fun rules(accountId: String): List<AutomationRule> = jdbc.query(
        "SELECT rule_json FROM automation_rules WHERE owner_id = ? ORDER BY created_at, id",
        { rs, _ -> AutomationJson.decodeFromString<AutomationRule>(rs.getString("rule_json")) },
        UUID.fromString(accountId),
    )

    fun rule(accountId: String, id: String): AutomationRule? = jdbc.query(
        "SELECT rule_json FROM automation_rules WHERE owner_id = ? AND id = ?",
        { rs, _ -> AutomationJson.decodeFromString<AutomationRule>(rs.getString("rule_json")) },
        UUID.fromString(accountId), id,
    ).firstOrNull()

    fun saveRule(rule: AutomationRule): AutomationRule {
        val json = AutomationJson.encodeToString(rule)
        if (rule(rule.accountId, rule.id) == null) {
            jdbc.update(
                "INSERT INTO automation_rules (id, owner_id, name, enabled, rule_json, created_at, updated_at, version) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                rule.id, UUID.fromString(rule.accountId), rule.name, rule.enabled, json,
                rule.createdAt.ts(), rule.updatedAt.ts(), rule.version,
            )
        } else {
            jdbc.update(
                "UPDATE automation_rules SET name = ?, enabled = ?, rule_json = ?, updated_at = ?, version = ? WHERE id = ? AND owner_id = ?",
                rule.name, rule.enabled, json, rule.updatedAt.ts(), rule.version, rule.id, UUID.fromString(rule.accountId),
            )
        }
        return rule
    }

    fun deleteRule(accountId: String, id: String): Boolean = jdbc.update(
        "DELETE FROM automation_rules WHERE owner_id = ? AND id = ?", UUID.fromString(accountId), id,
    ) > 0

    fun insertExecution(execution: ExecutionRecord): Boolean = jdbc.update(
        "INSERT INTO automation_executions (id, owner_id, event_id, rule_id, state, attempt_count, execution_json, next_attempt_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT (id) DO NOTHING",
        execution.id, UUID.fromString(execution.accountId), execution.eventId, execution.ruleId,
        execution.state.name, execution.attemptCount, AutomationJson.encodeToString(execution),
        execution.nextAttemptAt?.ts(),
    ) > 0

    fun updateExecution(execution: ExecutionRecord): Boolean = jdbc.update(
        "UPDATE automation_executions SET state = ?, attempt_count = ?, execution_json = ?, next_attempt_at = ? WHERE id = ? AND owner_id = ?",
        execution.state.name, execution.attemptCount, AutomationJson.encodeToString(execution),
        execution.nextAttemptAt?.ts(), execution.id, UUID.fromString(execution.accountId),
    ) > 0

    fun execution(accountId: String, id: String): ExecutionRecord? = jdbc.query(
        "SELECT execution_json FROM automation_executions WHERE owner_id = ? AND id = ?",
        { rs, _ -> AutomationJson.decodeFromString<ExecutionRecord>(rs.getString("execution_json")) },
        UUID.fromString(accountId), id,
    ).firstOrNull()

    fun executions(accountId: String, limit: Int): List<ExecutionRecord> = jdbc.query(
        "SELECT execution_json FROM automation_executions WHERE owner_id = ? ORDER BY event_id DESC, id DESC LIMIT ?",
        { rs, _ -> AutomationJson.decodeFromString<ExecutionRecord>(rs.getString("execution_json")) },
        UUID.fromString(accountId), limit,
    )
}
