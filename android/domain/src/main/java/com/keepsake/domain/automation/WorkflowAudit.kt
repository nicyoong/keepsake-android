package com.keepsake.domain.automation

internal fun workflowAudit(
    id: String, accountId: String, eventId: String?, ruleId: String?,
    phase: String, message: String, now: Long, executionId: String? = null,
) = AutomationAuditEntry(id, accountId, executionId, eventId, ruleId, phase, message, occurredAt = now)
