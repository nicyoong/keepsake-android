package com.keepsake.domain.processing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProcessingStageTest {

    @Test
    fun `the happy path moves forward one stage at a time`() {
        val path = listOf(
            ProcessingStage.QUEUED,
            ProcessingStage.PROCESSING,
            ProcessingStage.EXTRACTING_TEXT,
            ProcessingStage.RUNNING_OCR,
            ProcessingStage.CHUNKING,
            ProcessingStage.COMPLETED,
        )
        path.zipWithNext().forEach { (from, to) ->
            assertTrue("$from to $to", from.canTransitionTo(to))
        }
    }

    @Test
    fun `a stage cannot be skipped or moved backwards`() {
        assertFalse(ProcessingStage.QUEUED.canTransitionTo(ProcessingStage.CHUNKING))
        assertFalse(ProcessingStage.CHUNKING.canTransitionTo(ProcessingStage.RUNNING_OCR))
        assertFalse(ProcessingStage.COMPLETED.canTransitionTo(ProcessingStage.QUEUED))
        assertFalse(ProcessingStage.PROCESSING.canTransitionTo(ProcessingStage.PROCESSING))
    }

    @Test
    fun `a failed run can be queued again but a completed one cannot`() {
        assertTrue(ProcessingStage.FAILED.canTransitionTo(ProcessingStage.QUEUED))
        assertTrue(ProcessingStage.CANCELLED.canTransitionTo(ProcessingStage.QUEUED))
        assertTrue(ProcessingStage.NEEDS_REVIEW.canTransitionTo(ProcessingStage.QUEUED))
    }

    @Test
    fun `terminal and running stages are reported honestly`() {
        assertTrue(ProcessingStage.COMPLETED.isTerminal)
        assertTrue(ProcessingStage.FAILED.isTerminal)
        assertFalse(ProcessingStage.CHUNKING.isTerminal)
        assertFalse(ProcessingStage.QUEUED.isRunning)
        assertTrue(ProcessingStage.RUNNING_OCR.isRunning)
        assertEquals(1f, ProcessingStage.COMPLETED.progress, 0f)
        assertEquals(0f, ProcessingStage.FAILED.progress, 0f)
    }
}
