package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.keepsake.domain.automation.AutomationReminder
import com.keepsake.domain.automation.AutomationRule
import com.keepsake.domain.automation.RuleTrigger
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomAutomationStoreTest {
    private val db by lazy { Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java).build() }
    private val store by lazy { RoomAutomationStore(db.automationDao()) }
    @After fun tearDown() = db.close()

    @Test
    fun `store exposes flows and account scoped records`() = runTest {
        store.saveReminder(AutomationReminder("rm1", "acct", "Renew", dueAt = 1_000L, createdAt = 10L))
        assertEquals("rm1", store.observeReminders("acct").first().single().id)
        assertEquals(1, store.reminders("acct").size)
        val rule = AutomationRule("r1", "acct", "Rule", trigger = RuleTrigger.FIELD_CONFIRMED, conditions = emptyList(), actions = emptyList(), createdAt = 10L)
        store.saveRule(rule)
        assertEquals("r1", store.observeRules("acct").first().single().id)
        assertEquals(0, store.rules("other").size)
    }
}
