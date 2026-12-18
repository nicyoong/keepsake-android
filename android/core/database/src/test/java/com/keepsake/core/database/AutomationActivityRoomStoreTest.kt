package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.keepsake.domain.automation.AutomationAuditEntry
import com.keepsake.domain.automation.AutomationNotification
import com.keepsake.domain.automation.AutomationReminder
import com.keepsake.domain.automation.AutomationSuggestion
import com.keepsake.domain.automation.AutomationTemplate
import com.keepsake.domain.automation.NotificationStatus
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AutomationActivityRoomStoreTest {
    private val db by lazy { Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java).build() }
    private val store by lazy { AutomationActivityRoomStore(db.automationDao()) }
    @After fun tearDown() = db.close()

    @Test
    fun `reminders notifications suggestions and audits persist with dedupe`() = runTest {
        val reminder = AutomationReminder("rm1", "acct", "Renew", dueAt = 1_000L, createdAt = 10L)
        assertTrue(store.saveReminder(reminder)); assertTrue(store.saveReminder(reminder.copy(title = "Renew policy")))
        assertEquals("Renew policy", store.reminder("acct", "rm1")?.title)
        val notification = AutomationNotification("n1", "acct", "Due", "Body", "INVOICE", dedupeKey = "k1", createdAt = 10L, scheduledAt = 10L)
        assertTrue(store.saveNotification(notification))
        assertFalse(store.saveNotification(notification.copy(id = "n2")))
        assertTrue(store.saveNotification(notification.copy(status = NotificationStatus.READ)))
        assertEquals(NotificationStatus.READ, store.notification("acct", "n1")?.status)
        assertEquals(1, store.notifications("acct").size)
        val suggestion = AutomationSuggestion("s1", "acct", AutomationTemplate.INVOICE_DUE, "d1", fieldName = "due_date", value = "2026-06-01", evidenceSummary = "e", uncertain = false, dedupeKey = "sd1", createdAt = 10L)
        assertTrue(store.saveSuggestion(suggestion)); assertFalse(store.saveSuggestion(suggestion.copy(id = "s2")))
        assertTrue(store.saveSuggestion(suggestion.copy(status = com.keepsake.domain.automation.SuggestionStatus.APPROVED)))
        assertEquals(1, store.suggestions("acct").size)
        store.appendAudit(AutomationAuditEntry("a1", "acct", phase = "TEST", message = "ok", occurredAt = 10L))
        assertEquals("TEST", store.audits("acct", 10).single().phase)
    }
}
