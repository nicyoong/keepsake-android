package com.keepsake.core.database

import org.junit.Assert.assertEquals
import org.junit.Test

class AutomationRecordTest {
    @Test
    fun `record defaults keep retry fields empty and payload stable`() {
        val row = AutomationRecordEntity("acct", "EVENT", "e1", "e1", payloadJson = "{}")
        assertEquals(0, row.attempts)
        assertEquals(null, row.processedAt)
        assertEquals(null, row.nextAttemptAt)
        assertEquals("", row.sortKey)
    }
}
