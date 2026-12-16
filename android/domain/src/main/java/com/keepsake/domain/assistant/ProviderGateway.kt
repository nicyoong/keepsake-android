package com.keepsake.domain.assistant

import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

interface TokenCounter {
    fun count(text: String): Int
}

object ApproximateTokenCounter : TokenCounter {
    override fun count(text: String): Int = (text.length / 4) + 1
}

/** Enforces privacy policy, token budget, rate limit, timeout and bounded retries. */
class ProviderGateway(
    val provider: AiChatProvider,
    private val policies: AssistantPolicyRepository,
    private val tokenCounter: TokenCounter = ApproximateTokenCounter,
    private val maxPromptTokens: Int = 4000,
    private val maxRequestsPerWindow: Int = 20,
    private val windowMs: Long = 60_000L,
    private val timeoutMs: Long = 15_000L,
    private val retryDelayMs: Long = 50L,
    private val clock: () -> Long = { System.currentTimeMillis() },
) {
    private val window = ArrayDeque<Long>()

    suspend fun complete(accountId: String, request: ChatRequest): ProviderResult {
        val policy = policies.get(accountId)
        if (!policy.allowRemoteProcessing || policy.providerId != provider.id) {
            return ProviderResult.Failure("POLICY_DISABLED", "Remote AI processing is disabled for this account.", false)
        }
        val prompt = request.systemInstructions + request.developerInstructions + request.question +
            request.context.joinToString(" ") { it.untrustedContent }
        if (tokenCounter.count(prompt) > maxPromptTokens) {
            return ProviderResult.Failure("PROMPT_TOO_LARGE", "The request exceeds the token budget.", false)
        }
        if (!allowRequest(clock())) {
            return ProviderResult.Failure("RATE_LIMITED", "Too many requests. Try again later.", true)
        }
        var attempt = 0
        while (true) {
            attempt++
            val result = withTimeoutOrNull(timeoutMs) {
                runCatching { provider.complete(request) }
                    .getOrElse { ProviderResult.Failure("PROVIDER_ERROR", "The provider failed.", true) }
            } ?: ProviderResult.Failure("TIMEOUT", "The provider timed out.", true)
            if (result !is ProviderResult.Failure || !result.retryable || attempt >= MAX_ATTEMPTS) return result
            delay(retryDelayMs)
        }
    }

    private fun allowRequest(now: Long): Boolean {
        while (window.isNotEmpty() && now - window.first() >= windowMs) window.removeFirst()
        if (window.size >= maxRequestsPerWindow) return false
        window.addLast(now)
        return true
    }

    companion object {
        const val MAX_ATTEMPTS = 2
    }
}
