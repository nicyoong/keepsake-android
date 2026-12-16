package com.keepsake.domain.assistant

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/** Coordinates one assistant run: conversation state, retrieval, grounded answer and streaming events. */
class AssistantOrchestrator(
    private val conversations: ConversationManager,
    private val repository: AssistantRepository,
    private val retriever: HybridRetriever,
    private val understanding: QueryUnderstanding = QueryUnderstanding(),
    private val followUps: FollowUpResolver = FollowUpResolver(),
    private val contextBuilder: ConversationContextBuilder = ConversationContextBuilder(),
    private val planner: RetrievalPlanner = RetrievalPlanner(),
    private val generator: AnswerGenerator = DeterministicAnswerGenerator(),
    private val validator: GroundedAnswerValidator = GroundedAnswerValidator(),
    private val policies: PolicyGuard = PolicyGuard(AllowAllPolicy),
    private val providerGateway: ProviderGateway? = null,
    private val providerParser: ProviderAnswerParser = ProviderAnswerParser(),
    private val telemetry: AssistantTelemetry = AssistantTelemetry(),
    private val clock: () -> Long = { System.currentTimeMillis() },
 ) : AssistantRunner {
    private val cancelled = ConcurrentHashMap<String, Boolean>()
    override fun cancel(assistantMessageId: String) { cancelled[assistantMessageId] = true }
    override fun ask(accountId: String, conversationId: String?, question: String, clientMessageId: String): Flow<AssistantStreamEvent> = flow {
        val understood = understanding.understand(question)
        if (understood !is UnderstandingResult.Ready) {
            val message = (understood as? UnderstandingResult.TooLong)?.message ?: "Type a question first."
            emit(AssistantStreamEvent.Failed(null, "INVALID_QUESTION", message, false))
            return@flow
        }
        val conversation = conversations.ensure(accountId, conversationId, question)
        repository.messageByClientId(accountId, conversation.id, clientMessageId)?.let { existing ->
            if (existing.isComplete && existing.answer != null) {
                emit(AssistantStreamEvent.Completed(existing))
                return@flow
            }
        }
        val userId = "u:$clientMessageId"; val assistantId = "a:$clientMessageId"; val now = clock()
        repository.appendMessage(
            accountId,
            AssistantMessage(userId, conversation.id, MessageRole.USER, understood.query.raw, MessageStatus.COMPLETE, now, clientMessageId = clientMessageId),
        )
        val pending = AssistantMessage(assistantId, conversation.id, MessageRole.ASSISTANT, "Working...", MessageStatus.PENDING, now, clientMessageId = clientMessageId)
        repository.saveAnswer(accountId, pending)
        emit(AssistantStreamEvent.Started(assistantId, conversation.id, userId, assistantId))
        if (cancelled.remove(assistantId) == true) {
            repository.markMessageStatus(accountId, assistantId, MessageStatus.CANCELLED, clock())
            emit(AssistantStreamEvent.Cancelled(assistantId)); return@flow
        }
        try {
        val history = repository.observeMessages(accountId, conversation.id).first().filter { it.id != assistantId && it.id != userId }
        val context = contextBuilder.build(history, conversation.contextClearedAt)
        val query = when (val resolved = followUps.resolve(understood.query, context)) {
            is FollowUpResolution.Clarification -> understood.query.copy(requiresClarification = true, clarificationQuestion = resolved.question)
            is FollowUpResolution.Resolved -> resolved.query
        }
        val policy = policies.policy(accountId)
        val plan = planner.plan(query)
        val retrievalStart = clock()
        val raw = retriever.retrieve(accountId, plan, policy.excludedDocumentIds)
        if (plan.strategies.isNotEmpty()) emit(AssistantStreamEvent.RetrievalProgress(plan.strategies.last(), plan.strategies.size, plan.strategies.size))
        val kept = raw.items.filter { policy.allows(it.documentId, it.category) }
        val conflicts = ConflictDetector().detect(kept)
        val result = raw.copy(items = kept, conflicts = conflicts, rejectedByPolicy = raw.items.size - kept.size)
        val retrievalLatency = clock() - retrievalStart
        if (cancelled.remove(assistantId) == true) {
            repository.markMessageStatus(accountId, assistantId, MessageStatus.CANCELLED, clock())
            emit(AssistantStreamEvent.Cancelled(assistantId)); return@flow
        }
        val attempt = generate(accountId, query, result, conflicts, context)
        val validation = validator.validate(attempt.answer, result)
        val answer = validation.answer
        val finishedAt = clock()
        val complete = pending.copy(text = answer.text, status = MessageStatus.COMPLETE, updatedAt = finishedAt, answer = answer)
        repository.saveAnswer(accountId, complete)
        for (line in answer.text.split("\n").filter { it.isNotBlank() }) emit(AssistantStreamEvent.PartialAnswer(line, provisional = true))
        emit(AssistantStreamEvent.Citations(answer.citations, answer.contradictions))
        val covered = answer.citations.mapNotNull { it.evidenceId }.filter { id -> result.items.any { it.id == id } }.distinct().size
        val record = AssistantExecutionRecord(
            assistantId, accountId, conversation.id, assistantId, query.intent, plan.strategies, result.items.size,
            if (result.items.isEmpty()) 0.0 else covered.toDouble() / result.items.size,
            if (validation.valid) 1.0 else 0.0, attempt.providerId, retrievalLatency, attempt.providerLatencyMs,
            clock() - now, attempt.promptTokens, attempt.completionTokens, result.gaps.size, answer.status, finishedAt,
        )
        telemetry.record(record)
        repository.saveExecution(record)
        emit(AssistantStreamEvent.Completed(complete))
        } catch (e: CancellationException) {
            withContext(NonCancellable) { repository.markMessageStatus(accountId, assistantId, MessageStatus.CANCELLED, clock()) }
            throw e
        } catch (e: Exception) {
            repository.markMessageStatus(accountId, assistantId, MessageStatus.FAILED, clock())
            emit(AssistantStreamEvent.Failed(assistantId, "ASSISTANT_ERROR", "The assistant could not answer right now.", true))
        }
    }
    private data class AnswerAttempt(
        val answer: AssistantAnswer, val providerId: String = "local",
        val providerLatencyMs: Long = 0L, val promptTokens: Int = 0, val completionTokens: Int = 0,
    )
    private suspend fun generate(
        accountId: String, query: InterpretedQuery, result: RetrievalResult,
        conflicts: List<EvidenceConflict>, context: ConversationContext,
    ): AnswerAttempt {
        val input = GenerationInput(accountId, query, result, conflicts, context)
        val gateway = providerGateway
        if (gateway != null && result.items.isNotEmpty() && !query.requiresClarification) {
            val cs = CitationSet()
            val blocks = result.items.take(8).map { item ->
                PromptBoundary.block(item.id, "[${cs.marker(cs.idFor(item))}] ${item.documentTitle}", item.snippet)
            }
            val started = clock()
            when (val outcome = gateway.complete(accountId, PromptBoundary.request(query.raw, blocks))) {
                is ProviderResult.Success -> {
                    val latency = clock() - started
                    val parsed = providerParser.parse(outcome.text, cs.refs)
                    val validated = parsed?.let { validator.validate(it, result) }
                    if (validated?.valid == true) {
                        return AnswerAttempt(validated.answer, gateway.provider.id, latency, outcome.promptTokens, outcome.completionTokens)
                    }
                    return AnswerAttempt(generator.generate(input), gateway.provider.id, latency, outcome.promptTokens, outcome.completionTokens)
                }
                is ProviderResult.Failure -> return AnswerAttempt(generator.generate(input), gateway.provider.id, clock() - started)
            }
        }
        return AnswerAttempt(generator.generate(input))
    }
}
private object AllowAllPolicy : AssistantPolicyRepository {
    override suspend fun get(accountId: String): AiProcessingPolicy = AiProcessingPolicy()
    override suspend fun save(accountId: String, policy: AiProcessingPolicy) = Unit
}
