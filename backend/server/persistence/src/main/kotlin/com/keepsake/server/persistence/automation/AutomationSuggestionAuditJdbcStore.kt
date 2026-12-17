package com.keepsake.server.persistence.automation

import com.keepsake.server.domain.automation.AuditRecord
import com.keepsake.server.domain.automation.SuggestionRecord
import java.util.UUID
import kotlinx.serialization.encodeToString
import org.springframework.dao.DuplicateKeyException
import org.springframework.jdbc.core.JdbcTemplate

class AutomationSuggestionAuditJdbcStore(private val jdbc: JdbcTemplate) {
    fun suggestions(accountId: String): List<SuggestionRecord> = jdbc.query(
        "SELECT suggestion_json FROM automation_suggestions WHERE owner_id = ? ORDER BY id",
        { rs, _ -> AutomationJson.decodeFromString<SuggestionRecord>(rs.getString("suggestion_json")) },
        UUID.fromString(accountId),
    )

    fun suggestion(accountId: String, id: String): SuggestionRecord? = jdbc.query(
        "SELECT suggestion_json FROM automation_suggestions WHERE owner_id = ? AND id = ?",
        { rs, _ -> AutomationJson.decodeFromString<SuggestionRecord>(rs.getString("suggestion_json")) },
        UUID.fromString(accountId), id,
    ).firstOrNull()

    fun saveSuggestion(suggestion: SuggestionRecord): SuggestionRecord {
        val json = AutomationJson.encodeToString(suggestion)
        if (suggestion(suggestion.accountId, suggestion.id) != null) {
            jdbc.update(
                "UPDATE automation_suggestions SET status = ?, suggestion_json = ? WHERE id = ? AND owner_id = ?",
                suggestion.status, json, suggestion.id, UUID.fromString(suggestion.accountId),
            )
        } else {
            try {
                jdbc.update(
                    "INSERT INTO automation_suggestions (id, owner_id, status, dedupe_key, suggestion_json) VALUES (?, ?, ?, ?, ?)",
                    suggestion.id, UUID.fromString(suggestion.accountId), suggestion.status,
                    suggestion.dedupeKey, json,
                )
            } catch (_: DuplicateKeyException) {
                return jdbc.query("SELECT suggestion_json FROM automation_suggestions WHERE owner_id = ? AND dedupe_key = ?",
                    { rs, _ -> AutomationJson.decodeFromString<SuggestionRecord>(rs.getString("suggestion_json")) },
                    UUID.fromString(suggestion.accountId), suggestion.dedupeKey).firstOrNull() ?: suggestion
            }
        }
        return suggestion
    }

    fun appendAudit(record: AuditRecord) {
        jdbc.update(
            "INSERT INTO automation_audit (id, owner_id, execution_id, event_id, rule_id, phase, message, occurred_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
            record.id, UUID.fromString(record.accountId), record.executionId, record.eventId,
            record.ruleId, record.phase, record.message, record.occurredAt.ts(),
        )
    }

    fun audits(accountId: String, limit: Int): List<AuditRecord> = jdbc.query(
        "SELECT id, owner_id::text AS owner_id, execution_id, event_id, rule_id, phase, message, occurred_at FROM automation_audit WHERE owner_id = ? ORDER BY occurred_at DESC, id DESC LIMIT ?",
        { rs, _ ->
            AuditRecord(rs.getString("id"), rs.getString("owner_id"), rs.getString("execution_id"),
                rs.getString("event_id"), rs.getString("rule_id"), rs.getString("phase"),
                rs.getString("message"), rs.getTimestamp("occurred_at").ms())
        }, UUID.fromString(accountId), limit,
    )
}
