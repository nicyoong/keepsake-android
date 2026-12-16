package com.keepsake.domain.assistant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
class AssistantTelemetryTest {
    private fun record(status: AnswerStatus, coverage: Double = 1.0, validity: Double = 1.0) = AssistantExecutionRecord(
        id = "x1", accountId = "acct-a", conversationId = "c1", messageId = "m1", intent = AssistantIntent.FIELD_LOOKUP,
        strategies = listOf(RetrievalStrategy.STRUCTURED_FIELDS), retrievedCount = 2, evidenceCoverage = coverage,
        citationValidity = validity, providerId = "local", retrievalLatencyMs = 10, providerLatencyMs = 0,
        totalLatencyMs = 20, promptTokens = 0, completionTokens = 0, failedRetrievals = 1, status = status, createdAt = 1L,
    )
    @Test
    fun `telemetry computes operational metrics without storing personal content`() {
        val telemetry = AssistantTelemetry()
        telemetry.record(record(AnswerStatus.GROUNDED))
        telemetry.record(record(AnswerStatus.INSUFFICIENT_EVIDENCE, coverage = 0.0, validity = 0.0))
        telemetry.feedback("acct-a", FeedbackRating.CORRECTION)
        telemetry.feedback("acct-a", FeedbackRating.HELPFUL)
        val snapshot = telemetry.snapshot()
        assertEquals(2, snapshot.queries); assertEquals(20.0, snapshot.averageQueryLatencyMs, 0.001)
        assertEquals(0.5, snapshot.averageEvidenceCoverage, 0.001); assertEquals(0.5, snapshot.citationValidity, 0.001)
        assertEquals(2, snapshot.failedRetrievals); assertEquals(0.5, snapshot.unsupportedAnswerRate, 0.001)
        assertEquals(0.5, snapshot.userCorrectionRate, 0.001)
        assertFalse(record(AnswerStatus.GROUNDED).toString().contains("question"))
    }
}
