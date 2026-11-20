package com.keepsake.domain.ingest

import org.junit.Assert.assertEquals
import org.junit.Test

class FakeIngestionSchedulerTest {

    @Test
    fun `scheduling records each document once`() {
        val scheduler = FakeIngestionScheduler()

        scheduler.schedule("d1")
        scheduler.schedule("d2")

        assertEquals(listOf("d1", "d2"), scheduler.scheduled)
    }
}
