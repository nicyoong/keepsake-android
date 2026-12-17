package com.keepsake.domain.assistant
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProviderGatewayTest {
    private class FixedPolicy(val value: AiProcessingPolicy) : AssistantPolicyRepository {
        override suspend fun get(accountId: String) = value
        override suspend fun save(accountId: String, policy: AiProcessingPolicy) = Unit
    }
    private class FakeProvider(override val id: String, var result: ProviderResult, var calls: Int = 0) : AiChatProvider {
        override suspend fun complete(request: ChatRequest): ProviderResult { calls++; return result }
    }
    private fun request(text: String = "Expires on 2026-06-30") = EvidenceBoundary.request("When does it expire?", listOf(EvidenceBoundary.block("e1", "Policy", text)))
    private val enabled = FixedPolicy(AiProcessingPolicy(allowRemoteProcessing = true, providerId = "remote"))
    @Test
    fun `policy and token budget block a remote request before the provider is called`() = runTest {
        val provider = FakeProvider("remote", ProviderResult.Success("{}", 1, 1))
        val disabled = ProviderGateway(provider, FixedPolicy(AiProcessingPolicy()))
        val blocked = disabled.complete("acct-a", request()) as ProviderResult.Failure
        assertEquals("POLICY_DISABLED", blocked.code)
        val small = ProviderGateway(provider, enabled, ApproximateTokenCounter, maxInputTokens = 5)
        assertEquals("REQUEST_TOO_LARGE", (small.complete("acct-a", request()) as ProviderResult.Failure).code)
        assertEquals(0, provider.calls)
    }
    @Test
    fun `timeouts, retries and rate limits are bounded`() = runTest {
        val provider = FakeProvider("remote", ProviderResult.Failure("UPSTREAM", "busy", true))
        val gateway = ProviderGateway(provider, enabled, retryDelayMs = 1L)
        assertEquals("UPSTREAM", (gateway.complete("acct-a", request()) as ProviderResult.Failure).code)
        assertEquals(ProviderGateway.MAX_ATTEMPTS, provider.calls)
        val limited = ProviderGateway(provider, enabled, maxRequestsPerWindow = 1)
        assertTrue(limited.complete("acct-a", request()) is ProviderResult.Failure)
        assertEquals("RATE_LIMITED", (limited.complete("acct-a", request()) as ProviderResult.Failure).code)
    }
}
