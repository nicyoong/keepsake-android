package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.keepsake.domain.automation.AutomationRule
import com.keepsake.domain.automation.DomainEvent
import com.keepsake.domain.automation.DomainEventType
import com.keepsake.domain.automation.RuleTrigger
import com.keepsake.domain.automation.WorkflowExecution
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AutomationEventRoomStoreTest {
    private val db by lazy { Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java).build() }
    private val store by lazy { AutomationEventRoomStore(db.automationDao()) }
    @After fun tearDown() = db.close()
    @Test
    fun `events rules and executions are idempotent and account scoped`() = runTest {
        val event = DomainEvent("e1", DomainEventType.DOCUMENT_IMPORTED, "acct", "document", "d1", 1_000L)
        assertTrue(store.enqueueEvent(event)); assertFalse(store.enqueueEvent(event))
        assertEquals(1, store.pendingEvents(1_000L, 10).size)
        assertTrue(store.markEventProcessed("acct", "e1", 1_001L))
        assertTrue(store.pendingEvents(1_000L, 10).isEmpty())
        val rule = AutomationRule("r1", "acct", "Rule", trigger = RuleTrigger.FIELD_CONFIRMED, conditions = emptyList(), actions = emptyList(), createdAt = 10L)
        assertTrue(store.saveRule(rule)); assertTrue(store.saveRule(rule.copy(enabled = false, version = 2)))
        assertEquals("acct", store.rule("acct", "r1")?.accountId); assertEquals(null, store.rule("other", "r1"))
        assertEquals(false, store.rules("acct").single().enabled)
        val exec = WorkflowExecution("x1", "acct", "e1", "r1", state = com.keepsake.domain.automation.WorkflowState.RUNNING, idempotencyKey = "x1")
        assertTrue(store.insertExecution(exec)); assertFalse(store.insertExecution(exec))
        assertTrue(store.updateExecution(exec)); assertNotNull(store.execution("acct", "x1"))
        assertTrue(store.deleteRule("acct", "r1"))
    }
}
