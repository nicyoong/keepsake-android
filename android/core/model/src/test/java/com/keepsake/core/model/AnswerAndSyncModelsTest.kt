package com.keepsake.core.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AnswerAndSyncModelsTest {

    @Test
    fun `an answer keeps claims and citations`() {
        val claim = Claim("c1", "Rent is due", 0.9f)
        val citation = Citation("c1", "s1")
        val answer = Answer("When is rent due?", listOf(claim), listOf(citation))
        assertEquals(1, answer.claims.size)
        assertTrue(answer.citations.single().resolved)
        assertEquals("Rent is due", answer.claims.single().text)
    }

    @Test
    fun `a tag keeps its name and creation time`() {
        val tag = Tag(id = "t1", name = "home")
        assertEquals("home", tag.name)
        assertEquals(0L, tag.createdAt)
    }

    @Test
    fun `a sync operation defaults its vector and payload`() {
        val op = SyncOp(
            id = "o1",
            userId = "u1",
            targetKind = TargetKind.DOCUMENT,
            targetId = "d1",
            op = OpKind.PUT,
            checksum = "abc",
            committedAt = 10L,
        )
        assertTrue(op.vector.isEmpty())
        assertEquals(TargetKind.DOCUMENT, op.targetKind)
        assertEquals(OpKind.PUT, op.op)
    }

    @Test
    fun `target and operation kinds cover the contract`() {
        assertEquals(
            listOf("DOCUMENT", "CHUNK", "ENTITY", "RELATION", "TAG"),
            TargetKind.entries.map { it.name },
        )
        assertEquals(listOf("PUT", "DELETE", "PATCH"), OpKind.entries.map { it.name })
    }

    @Test
    fun `ingest progress keeps the document and state`() {
        val progress = IngestProgress("d1", IngestState.PARSING)
        assertEquals("d1", progress.documentId)
        assertEquals(IngestState.PARSING, progress.state)
    }

    @Test
    fun `only completed jobs are terminal`() {
        assertFalse(ProcessingJobStatus.QUEUED.isTerminal)
        assertFalse(ProcessingJobStatus.RUNNING.isTerminal)
        assertTrue(ProcessingJobStatus.SUCCEEDED.isTerminal)
        assertTrue(ProcessingJobStatus.FAILED.isTerminal)
        assertTrue(ProcessingJobStatus.CANCELLED.isTerminal)
        assertFalse(SyncOperationStatus.PENDING.isTerminal)
        assertFalse(SyncOperationStatus.IN_FLIGHT.isTerminal)
        assertFalse(SyncOperationStatus.FAILED.isTerminal)
        assertTrue(SyncOperationStatus.COMPLETED.isTerminal)
    }

    @Test
    fun `a processing job defaults its retry budget`() {
        val job = ProcessingJob("j1", "d1", ProcessingJobType.PARSE, ProcessingJobStatus.QUEUED)
        assertEquals(3, job.maxAttempts)
        assertEquals(0, job.attemptCount)
    }
}
