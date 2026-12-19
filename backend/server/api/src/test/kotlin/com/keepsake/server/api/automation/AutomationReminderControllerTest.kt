package com.keepsake.server.api.automation

import com.keepsake.server.api.TestMvc
import com.keepsake.server.domain.automation.*
import io.mockk.*
import java.util.UUID
import org.junit.jupiter.api.*
import org.springframework.http.MediaType
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.*

class AutomationReminderControllerTest {
    private val owner: UUID = UUID.fromString("00000000-0000-0000-0000-000000000001")
    private val service = mockk<AutomationService>()
    private lateinit var mvc: MockMvc
    private val reminder = ReminderRecord("rm1", owner.toString(), "Renew", dueAt = 1_000L, createdAt = 10L)
    private val notification = NotificationRecord("n1", owner.toString(), "Due", "Body", "INVOICE", dedupeKey = "k1", createdAt = 10L, scheduledAt = 10L)
    private fun principal() = UsernamePasswordAuthenticationToken(owner.toString(), null)
    @BeforeEach fun setUp() {
        mockkStatic("com.keepsake.server.domain.automation.AutomationUserOpsKt")
        mvc = TestMvc.build(AutomationReminderController(service))
    }
    @AfterEach fun tearDown() = unmockkAll()
    @Test fun `reminders support complete dismiss and snooze`() {
        every { service.listReminders(owner) } returns listOf(reminder)
        every { service.completeReminder(owner, "rm1") } returns reminder.copy(status = ReminderStatus.COMPLETED)
        every { service.dismissReminder(owner, "rm1") } returns reminder.copy(status = ReminderStatus.DISMISSED)
        every { service.snoozeReminder(owner, "rm1", 5_000L) } returns reminder.copy(dueAt = 5_000L)
        mvc.perform(get("/api/v1/automation/reminders").principal(principal())).andExpect(status().isOk).andExpect(jsonPath("$[0].id").value("rm1"))
        mvc.perform(post("/api/v1/automation/reminders/rm1/complete").principal(principal())).andExpect(status().isOk)
        mvc.perform(post("/api/v1/automation/reminders/rm1/dismiss").principal(principal())).andExpect(status().isOk)
        mvc.perform(post("/api/v1/automation/reminders/rm1/snooze").principal(principal()).contentType(MediaType.APPLICATION_JSON).content("""{"until":5000}""")).andExpect(status().isOk).andExpect(jsonPath("$.dueAt").value(5000))
    }
    @Test fun `notifications support read and dismiss`() {
        every { service.listNotifications(owner) } returns listOf(notification)
        every { service.markNotificationRead(owner, "n1") } returns notification.copy(status = NotificationStatus.READ)
        every { service.dismissNotification(owner, "n1") } returns notification.copy(status = NotificationStatus.DISMISSED)
        mvc.perform(get("/api/v1/automation/notifications").principal(principal())).andExpect(status().isOk).andExpect(jsonPath("$[0].id").value("n1"))
        mvc.perform(post("/api/v1/automation/notifications/n1/read").principal(principal())).andExpect(status().isOk).andExpect(jsonPath("$.status").value("READ"))
        mvc.perform(post("/api/v1/automation/notifications/n1/dismiss").principal(principal())).andExpect(status().isOk).andExpect(jsonPath("$.status").value("DISMISSED"))
    }
}
