package com.keepsake.app.automation

import com.keepsake.core.reminders.AutomationWorkScheduler
import com.keepsake.domain.automation.AutomationAccountProvider
import com.keepsake.domain.automation.AutomationEngine
import com.keepsake.domain.automation.AutomationManager
import com.keepsake.domain.automation.AutomationRule
import com.keepsake.domain.automation.AutomationStore
import com.keepsake.domain.automation.AutomationTemplate
import com.keepsake.domain.automation.BuiltInAutomationTemplates
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AutomationViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `init loads the account, observes lists and processes pending work`() = runTest(dispatcher) {
        val rule: AutomationRule =
            BuiltInAutomationTemplates.build(AutomationTemplate.INVOICE_DUE, "acct", "r1", 1L)
        val store = mockk<AutomationStore> {
            every { observeRules("acct") } returns MutableStateFlow(listOf(rule))
            every { observeReminders("acct") } returns MutableStateFlow(emptyList())
            every { observeNotifications("acct") } returns MutableStateFlow(emptyList())
            every { observeSuggestions("acct") } returns MutableStateFlow(emptyList())
        }
        val account = object : AutomationAccountProvider {
            override suspend fun activeAccountId() = "acct"
        }
        val manager = mockk<AutomationManager>(relaxed = true)
        val engine = mockk<AutomationEngine>(relaxed = true)
        val scheduler = mockk<AutomationWorkScheduler>(relaxed = true)
        val viewModel = AutomationViewModel(manager, store, engine, account, scheduler)
        backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        assertEquals("acct", viewModel.uiState.value.accountId)
        assertEquals(listOf("r1"), viewModel.uiState.value.rules.map { it.id })
        assertEquals(emptyList<String>(), viewModel.uiState.value.reminders.map { it.id })
        coVerify { engine.processPending() }
        coVerify { scheduler.ensurePeriodic() }
    }
}
