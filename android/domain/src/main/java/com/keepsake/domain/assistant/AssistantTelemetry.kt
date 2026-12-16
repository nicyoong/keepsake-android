package com.keepsake.domain.assistant

/** Operational metrics only. It never stores question text, snippets or document content. */
data class AssistantExecutionRecord(
    val id: String, val accountId: String, val conversationId: String, val messageId: String,
    val intent: AssistantIntent, val strategies: List<RetrievalStrategy>, val retrievedCount: Int,
    val evidenceCoverage: Double, val citationValidity: Double, val providerId: String,
    val retrievalLatencyMs: Long, val providerLatencyMs: Long, val totalLatencyMs: Long,
    val promptTokens: Int, val completionTokens: Int, val failedRetrievals: Int,
    val status: AnswerStatus, val createdAt: Long,
) {
    init {
        require(id.isNotBlank() && accountId.isNotBlank() && conversationId.isNotBlank() && messageId.isNotBlank())
        require(evidenceCoverage in 0.0..1.0 && citationValidity in 0.0..1.0) { "ratios must be in range" }
        require(retrievedCount >= 0 && failedRetrievals >= 0 && promptTokens >= 0 && completionTokens >= 0)
        require(retrievalLatencyMs >= 0 && providerLatencyMs >= 0 && totalLatencyMs >= 0)
    }
}

data class TelemetrySnapshot(
    val queries: Int, val averageQueryLatencyMs: Double, val averageRetrievalLatencyMs: Double,
    val averageEvidenceCoverage: Double, val citationValidity: Double, val failedRetrievals: Int,
    val unsupportedAnswerRate: Double, val userCorrectionRate: Double, val totalTokens: Int,
)

interface AssistantTelemetrySink {
    fun record(record: AssistantExecutionRecord)
    fun feedback(accountId: String, rating: FeedbackRating)
}

/** Keeps bounded in-memory operational metrics and forwards them to an optional sink. */
class AssistantTelemetry(private val sink: AssistantTelemetrySink? = null, private val maxRecords: Int = 500) {
    private val records = ArrayDeque<AssistantExecutionRecord>()
    private var feedbackTotal = 0
    private var corrections = 0

    fun record(record: AssistantExecutionRecord) {
        if (records.size >= maxRecords) records.removeFirst()
        records.addLast(record)
        sink?.record(record)
    }

    fun feedback(accountId: String, rating: FeedbackRating) {
        feedbackTotal++
        if (rating == FeedbackRating.CORRECTION) corrections++
        sink?.feedback(accountId, rating)
    }

    fun snapshot(): TelemetrySnapshot {
        val all = records.toList()
        val count = all.size
        fun average(selector: (AssistantExecutionRecord) -> Double): Double =
            if (count == 0) 0.0 else all.sumOf(selector) / count
        return TelemetrySnapshot(
            queries = count,
            averageQueryLatencyMs = average { it.totalLatencyMs.toDouble() },
            averageRetrievalLatencyMs = average { it.retrievalLatencyMs.toDouble() },
            averageEvidenceCoverage = average { it.evidenceCoverage },
            citationValidity = average { it.citationValidity },
            failedRetrievals = all.sumOf { it.failedRetrievals },
            unsupportedAnswerRate = if (count == 0) 0.0 else all.count {
                it.status == AnswerStatus.INSUFFICIENT_EVIDENCE || it.status == AnswerStatus.UNSUPPORTED
            } / count.toDouble(),
            userCorrectionRate = if (feedbackTotal == 0) 0.0 else corrections / feedbackTotal.toDouble(),
            totalTokens = all.sumOf { it.promptTokens + it.completionTokens },
        )
    }
}
