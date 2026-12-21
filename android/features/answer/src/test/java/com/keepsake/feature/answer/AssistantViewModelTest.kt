package com.keepsake.feature.answer
import com.keepsake.domain.DocumentRepository
import com.keepsake.domain.assistant.*
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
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
    @Test
    fun `send streams progress and provisional text then completes or fails with retry`() = runTest(dispatcher) {
        val repo = mockk<AssistantRepository>(relaxed = true)
        every { repo.observeConversations("acct-a") } returns flowOf(emptyList())
        val documents = mockk<DocumentRepository>()
        every { documents.observeActive() } returns flowOf(emptyList())
        val account = object : AssistantAccountProvider { override suspend fun activeAccountId() = "acct-a" }
        val policy = object : AssistantPolicyRepository {
            override suspend fun get(accountId: String) = AiProcessingPolicy()
            override suspend fun save(accountId: String, policy: AiProcessingPolicy) = Unit
        }
        val stream = kotlinx.coroutines.flow.MutableSharedFlow<AssistantStreamEvent>(extraBufferCapacity = 10)
        val asked = mutableListOf<String>()
        var cancelledId: String? = null
        val runner = object : AssistantRunner {
            override fun ask(accountId: String, conversationId: String?, question: String, clientMessageId: String): kotlinx.coroutines.flow.Flow<AssistantStreamEvent> { asked += question; return stream }
            override fun cancel(assistantMessageId: String) { cancelledId = assistantMessageId }
        }
        val vm = AssistantViewModel(runner, ConversationManager(repo), repo, policy, documents, account)
        advanceUntilIdle()
        vm.setInput(" When does the policy expire? ")
        vm.send()
        advanceUntilIdle()
        assertEquals(listOf("When does the policy expire?"), asked)
        assertEquals("", vm.uiState.value.input)
        assertTrue(vm.uiState.value.isStreaming)
        stream.emit(AssistantStreamEvent.Started("r1", "c1", "u1", "a1"))
        stream.emit(AssistantStreamEvent.RetrievalProgress(RetrievalStrategy.KEYWORD_SEARCH, 1, 2))
        stream.emit(AssistantStreamEvent.PartialAnswer("Draft", true))
        advanceUntilIdle()
        assertEquals("c1", vm.uiState.value.activeConversationId)
        assertTrue(vm.uiState.value.retrievalStatus!!.contains("keyword search"))
        assertTrue(vm.uiState.value.streamingProvisional)
        vm.cancel()
        assertEquals("a1", cancelledId)
        stream.emit(AssistantStreamEvent.Failed("a1", "PROVIDER", "Provider unavailable", true))
        advanceUntilIdle()
        assertEquals("Provider unavailable", vm.uiState.value.errorMessage)
        assertTrue(vm.uiState.value.canRetry)
        vm.retry()
        advanceUntilIdle()
        assertEquals(2, asked.size)
        stream.emit(AssistantStreamEvent.Completed(message("a2", "c1", MessageRole.ASSISTANT, MessageStatus.COMPLETE, AnswerStatus.GROUNDED)))
        advanceUntilIdle()
        assertTrue(!vm.uiState.value.isStreaming)
        assertEquals("", vm.uiState.value.streamingText)
    }
    @Test
    fun `conversation actions create, rename, clear and delete`() = runTest(dispatcher) {
        val repo = mockk<AssistantRepository>(relaxed = true)
        every { repo.observeConversations("acct-a") } returns flowOf(emptyList())
        every { repo.observeMessages("acct-a", any()) } returns flowOf(emptyList())
        coEvery { repo.createConversation("acct-a", any(), any()) } returns
            AssistantConversation("c2", "acct-a", "New conversation", 1L, 1L)
        val documents = mockk<DocumentRepository>()
        every { documents.observeActive() } returns flowOf(emptyList())
        val account = object : AssistantAccountProvider { override suspend fun activeAccountId() = "acct-a" }
        val policy = object : AssistantPolicyRepository {
            override suspend fun get(accountId: String) = AiProcessingPolicy()
            override suspend fun save(accountId: String, policy: AiProcessingPolicy) = Unit
        }
        val vm = AssistantViewModel(
            mockk<AssistantRunner>(relaxed = true), ConversationManager(repo), repo,
            policy, documents, account,
        )
        advanceUntilIdle()

        vm.newConversation()
        advanceUntilIdle()
        assertEquals("c2", vm.uiState.value.activeConversationId)
        vm.renameConversation("c2", "Policy")
        vm.clearContext()
        advanceUntilIdle()
        coVerify { repo.renameConversation("acct-a", "c2", "Policy", any()) }
        coVerify { repo.clearContext("acct-a", "c2", any()) }
        vm.deleteConversation("c2")
        advanceUntilIdle()
        coVerify { repo.deleteConversation("acct-a", "c2") }
        assertEquals(null, vm.uiState.value.activeConversationId)
    }

    @Test
    fun `citation opens a document event and feedback is saved`() = runTest(dispatcher) {
        val repo = mockk<AssistantRepository>(relaxed = true)
        every { repo.observeConversations("acct-a") } returns flowOf(emptyList())
        val documents = mockk<DocumentRepository>()
        every { documents.observeActive() } returns flowOf(emptyList())
        val account = object : AssistantAccountProvider { override suspend fun activeAccountId() = "acct-a" }
        val policy = object : AssistantPolicyRepository {
            override suspend fun get(accountId: String) = AiProcessingPolicy()
            override suspend fun save(accountId: String, policy: AiProcessingPolicy) = Unit
        }
        val vm = AssistantViewModel(
            mockk<AssistantRunner>(relaxed = true), ConversationManager(repo), repo,
            policy, documents, account,
        )
        advanceUntilIdle()
        val citation = CitationRef(
            "c1", "d1", 1, "Policy snippet", EvidenceSourceType.USER_CONFIRMED, true, pageNumber = 2,
        )

        vm.openCitation(citation)
        assertEquals(citation, vm.uiState.value.selectedCitation)
        val event = async(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) { vm.events.first() }
        vm.openCitedDocument()
        advanceUntilIdle()

        assertEquals(null, vm.uiState.value.selectedCitation)
        assertEquals(AssistantUiEvent.OpenDocument("d1", 2, "Policy snippet"), event.await())
        vm.submitFeedback("m1", FeedbackRating.HELPFUL)
        advanceUntilIdle()
        coVerify { repo.saveFeedback("acct-a", "m1", FeedbackRating.HELPFUL, any()) }
    }

    @Test
    fun `an unexpected runner error is reported with retry`() = runTest(dispatcher) {
        val repo = mockk<AssistantRepository>(relaxed = true)
        every { repo.observeConversations("acct-a") } returns flowOf(emptyList())
        val documents = mockk<DocumentRepository>()
        every { documents.observeActive() } returns flowOf(emptyList())
        val account = object : AssistantAccountProvider { override suspend fun activeAccountId() = "acct-a" }
        val policy = object : AssistantPolicyRepository {
            override suspend fun get(accountId: String) = AiProcessingPolicy()
            override suspend fun save(accountId: String, policy: AiProcessingPolicy) = Unit
        }
        val runner = object : AssistantRunner {
            override fun ask(
                accountId: String,
                conversationId: String?,
                question: String,
                clientMessageId: String,
            ): kotlinx.coroutines.flow.Flow<AssistantStreamEvent> = error("offline")
            override fun cancel(assistantMessageId: String) = Unit
        }
        val vm = AssistantViewModel(runner, ConversationManager(repo), repo, policy, documents, account)
        advanceUntilIdle()

        vm.send("When does it expire?")
        advanceUntilIdle()

        assertEquals("The assistant could not finish. Try again.", vm.uiState.value.errorMessage)
        assertTrue(vm.uiState.value.canRetry)
        assertTrue(!vm.uiState.value.isStreaming)
    }

    private fun message(id: String, conversationId: String, role: MessageRole = MessageRole.USER, status: MessageStatus = MessageStatus.COMPLETE, answerStatus: AnswerStatus? = null): AssistantMessage {
        val answer = answerStatus?.let { AssistantAnswer("Answer [1]", it, AnswerConfidence.HIGH) }
        return AssistantMessage(id, conversationId, role, "When does it expire?", status, 1L, answer = answer)
    }
}
