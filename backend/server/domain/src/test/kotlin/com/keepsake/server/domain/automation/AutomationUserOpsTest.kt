package com.keepsake.server.domain.automation

import com.keepsake.server.common.BadRequestException
import java.time.Instant
import java.time.ZoneId
import java.util.UUID
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class AutomationUserOpsTest {
    private val repo = FakeAutomationRepository()
    private var now = Instant.parse("2026-05-01T12:00:00Z").toEpochMilli()
    private val service = AutomationService(repo, clock = { now }, zone = { ZoneId.of("UTC") })
    private val account: UUID = UUID.fromString("00000000-0000-0000-0000-000000000001")

    @Test
    fun `suggestions require explicit approval`() {
        val suggestion = SuggestionRecord("s1", account.toString(), "INVOICE_DUE", "d1", "f1", "due_date", "2026-06-01", "document d1", false, "k1", createdAt = now)
        repo.saveSuggestion(suggestion)
        assertThat(service.approveSuggestion(account, "s1").enabled).isTrue(); assertThat(repo.suggestion(account.toString(), "s1")?.status).isEqualTo("APPROVED")
        assertThatThrownBy { service.approveSuggestion(account, "s1") }.isInstanceOf(BadRequestException::class.java)
        repo.saveSuggestion(suggestion.copy(id = "s2", dedupeKey = "k2"))
        assertThat(service.dismissSuggestion(account, "s2").status).isEqualTo("DISMISSED")
    }

    @Test
    fun `reminders notifications and suggestion actions enforce lifecycle`() {
        repo.saveRule(AutomationTemplates.build("INVOICE_DUE", account.toString(), now))
        repo.ownedDocuments += "$account:d1"
        service.publishEvent(account, DomainEvent("i1", account.toString(), EventType.EXTRACTED_FIELD_CONFIRMED, "document", "d1", now, payload = mapOf("fieldId" to "f2", "fieldName" to "due_date", "documentId" to "d1", "date" to "2026-06-10", "category" to "INVOICE")))
        service.processPending()
        val reminder = service.listReminders(account).first { it.title.contains("Invoice") }; assertThat(service.completeReminder(account, reminder.id).status).isEqualTo(ReminderStatus.COMPLETED); assertThatThrownBy { service.completeReminder(account, reminder.id) }.isInstanceOf(BadRequestException::class.java)
        repo.saveRule(AutomationTemplates.build("INVOICE_DUE", account.toString(), now).copy(id = "inbox-rule", actions = listOf(RuleAction.CreateInboxItem("Check invoice", "Open document"))))
        repo.saveRule(AutomationTemplates.build("INVOICE_DUE", account.toString(), now).copy(id = "notify-rule", actions = listOf(RuleAction.ScheduleNotification(listOf(7), 9, "Invoice due"))))
        now += 1_000L
        service.publishEvent(account, DomainEvent("i2", account.toString(), EventType.EXTRACTED_FIELD_CONFIRMED, "document", "d1", now, payload = mapOf("fieldId" to "f2", "fieldName" to "due_date", "documentId" to "d1", "date" to "2026-06-10", "category" to "INVOICE")))
        service.processPending()
        val inbox = service.listNotifications(account).first { it.status == NotificationStatus.DELIVERED }
        assertThat(service.markNotificationRead(account, inbox.id).status).isEqualTo(NotificationStatus.READ); assertThat(service.dismissNotification(account, inbox.id).status).isEqualTo(NotificationStatus.DISMISSED)
        val scheduled = service.listNotifications(account).first { it.status == NotificationStatus.SCHEDULED }
        assertThat(scheduled.deliveredAt).isNull()
        now = scheduled.scheduledAt
        assertThat(service.dispatchDueNotifications(now)).isEqualTo(1)
        assertThat(repo.notify(account.toString(), scheduled.id)?.status).isEqualTo(NotificationStatus.DISPATCHED)
    }
}
