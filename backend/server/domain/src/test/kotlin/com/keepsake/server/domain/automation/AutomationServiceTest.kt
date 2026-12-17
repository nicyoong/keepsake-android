package com.keepsake.server.domain.automation

import com.keepsake.server.common.BadRequestException
import java.time.Instant
import java.time.ZoneId
import java.util.UUID
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class AutomationServiceTest {
    private val repo = FakeAutomationRepository()
    private var now = Instant.parse("2026-05-01T12:00:00Z").toEpochMilli()
    private val service = AutomationService(repo, clock = { now }, zone = { ZoneId.of("UTC") })
    private val account: UUID = UUID.fromString("00000000-0000-0000-0000-000000000001")
    private fun fieldEvent(id: String, date: String = "2026-06-15") = DomainEvent(id, account.toString(), EventType.EXTRACTED_FIELD_CONFIRMED, "document", "d1", now, payload = mapOf("fieldId" to "f1", "fieldName" to "expiration_date", "documentId" to "d1", "date" to date, "category" to "INSURANCE"))
    @Test fun `confirmed event creates reminders once and reschedules on date change`() {
        repo.ownedDocuments += "$account:d1"; repo.saveRule(AutomationTemplates.build("INSURANCE_EXPIRATION", account.toString(), now)); assertThat(service.publishEvent(account, fieldEvent("e1"))).isTrue(); assertThat(service.processPending()).isEqualTo(1)
        assertThat(service.listReminders(account)).hasSize(3); assertThat(service.publishEvent(account, fieldEvent("e1"))).isFalse(); assertThat(service.processPending()).isZero(); assertThat(service.publishEvent(account, fieldEvent("e2", "2026-07-01"))).isTrue()
        service.processPending(); val reminders = service.listReminders(account)
        assertThat(reminders).hasSize(6); assertThat(reminders.count { it.status == ReminderStatus.CANCELLED }).isEqualTo(3)
        assertThat(reminders.filter { it.active }.map { it.dueDate }).containsExactly("2026-06-01", "2026-06-24", "2026-06-30")
        assertThat(service.listAudits(account)).isNotEmpty()
    }
    @Test fun `foreign documents and malformed events are rejected or audited`() {
        assertThatThrownBy { service.publishEvent(account, fieldEvent("e1")) }.isInstanceOf(BadRequestException::class.java)
        repo.enqueueEvent(DomainEvent("e3", account.toString(), EventType.TIMELINE_EVENT_CREATED, "document", "d1", now))
        service.processPending(); assertThat(service.listAudits(account).map { it.phase }).contains("EVENT_REJECTED")
        assertThat(service.listExecutions(account)).isEmpty()
    }
    @Test fun `failed actions retry with backoff and recover`() {
        repo.ownedDocuments += "$account:d1"; repo.saveRule(AutomationTemplates.build("INSURANCE_EXPIRATION", account.toString(), now))
        repo.failReminderSave = true; service.publishEvent(account, fieldEvent("e1")); service.processPending()
        assertThat(repo.executions(account.toString(), 10).single().state).isEqualTo(WorkflowState.RETRYING)
        repo.failReminderSave = false; now += 120_000L; service.processPending(); assertThat(repo.executions(account.toString(), 10).single().state).isEqualTo(WorkflowState.COMPLETED); assertThat(service.listReminders(account)).hasSize(3)
    }
}
