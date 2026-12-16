package com.keepsake.feature.answer
import com.keepsake.domain.DocumentRepository
import com.keepsake.domain.assistant.*
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
@OptIn(ExperimentalCoroutinesApi::class)
class AssistantViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()
    @Test
    fun `init loads policy, conversations and active messages from the account`() = runTest(dispatcher) {
        val repo = mockk<AssistantRepository>(relaxed = true)
        val conversation = AssistantConversation("c1", "acct-a", "Policy", 1L, 1L)
        every { repo.observeConversations("acct-a") } returns flowOf(listOf(conversation))
        every { repo.observeMessages("acct-a", "c1") } returns flowOf(listOf(message("m1", "c1")))
        val policy = object : AssistantPolicyRepository {
            override suspend fun get(accountId: String) = AiProcessingPolicy(retentionDays = 7)
            override suspend fun save(accountId: String, policy: AiProcessingPolicy) = Unit
        }
        val documents = mockk<DocumentRepository>()
        every { documents.observeActive() } returns flowOf(emptyList())
        val account = object : AssistantAccountProvider { override suspend fun activeAccountId() = "acct-a" }
        val runner = mockk<AssistantRunner>(relaxed = true)
        val vm = AssistantViewModel(runner, ConversationManager(repo), repo, policy, documents, account)
        advanceUntilIdle()
        vm.selectConversation("c1")
        advanceUntilIdle()
        assertEquals("Policy", vm.uiState.value.activeConversation?.title)
        assertEquals(listOf("m1"), vm.uiState.value.messages.map { it.id })
        vm.setInput("x".repeat(3000))
        assertEquals(AssistantViewModel.INPUT_LIMIT, vm.uiState.value.input.length)
        vm.toggleSettings()
        assertTrue(vm.uiState.value.showSettings)
        val saved = mutableListOf<AiProcessingPolicy>()
        val recording = object : AssistantPolicyRepository {
            override suspend fun get(accountId: String) = AiProcessingPolicy()
            override suspend fun save(accountId: String, policy: AiProcessingPolicy) { saved += policy }
        }
        val policyVm = AssistantViewModel(runner, ConversationManager(repo), repo, recording, documents, account)
        advanceUntilIdle()
        policyVm.setRemoteProcessing(true)
        policyVm.toggleExcludedDocument("d1")
        policyVm.setRetentionDays(14)
        advanceUntilIdle()
        assertTrue(policyVm.uiState.value.policy.allowRemoteProcessing)
        assertEquals("remote-default", policyVm.uiState.value.policy.providerId)
        assertEquals(setOf("d1"), policyVm.uiState.value.policy.excludedDocumentIds)
        assertEquals(14, policyVm.uiState.value.policy.retentionDays)
        assertEquals(3, saved.size)
    }
    private fun message(id: String, conversationId: String) = AssistantMessage(id, conversationId, MessageRole.USER, "When does it expire?", MessageStatus.COMPLETE, 1L)
}
