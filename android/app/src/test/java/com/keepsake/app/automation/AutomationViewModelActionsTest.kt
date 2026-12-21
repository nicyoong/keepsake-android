package com.keepsake.app.automation

import com.keepsake.core.reminders.AutomationWorkScheduler
import com.keepsake.domain.automation.AutomationAccountProvider
import com.keepsake.domain.automation.AutomationEngine
import com.keepsake.domain.automation.AutomationManager
import com.keepsake.domain.automation.AutomationNotification
import com.keepsake.domain.automation.AutomationReminder
import com.keepsake.domain.automation.AutomationRule
import com.keepsake.domain.automation.AutomationStore
import com.keepsake.domain.automation.AutomationSuggestion
import com.keepsake.domain.automation.AutomationTemplate
import com.keepsake.domain.automation.BuiltInAutomationTemplates
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AutomationViewModelActionsTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `template and item actions delegate to the manager`() = runTest(dispatcher) {
        val rule: AutomationRule =
            BuiltInAutomationTemplates.build(AutomationTemplate.INVOICE_DUE, "acct", "r1", 1L)
        val store = mockk<AutomationStore> {
            every { observeRules("acct") } returns MutableStateFlow(emptyList())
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
        advanceUntilIdle()
        val reminder = mockk<AutomationReminder> { every { id } returns "rem1" }
        val notification = mockk<AutomationNotification> { every { id } returns "n1" }
        val suggestion = mockk<AutomationSuggestion> { every { id } returns "s1" }

        viewModel.addTemplate(AutomationTemplate.INVOICE_DUE)
        viewModel.setRuleEnabled(rule, false)
        viewModel.deleteRule(rule)
        viewModel.completeReminder(reminder)
        viewModel.dismissReminder(reminder)
        viewModel.markNotificationRead(notification)
        viewModel.dismissNotification(notification)
        viewModel.approveSuggestion(suggestion)
        viewModel.dismissSuggestion(suggestion)
        viewModel.processNow()
        advanceUntilIdle()

        coVerify { manager.saveRule("acct", match { it.accountId == "acct" && it.trigger == rule.trigger }) }
        coVerify { manager.setRuleEnabled("acct", "r1", false) }
        coVerify { manager.deleteRule("acct", "r1") }
        coVerify { manager.completeReminder("acct", "rem1") }
        coVerify { manager.dismissReminder("acct", "rem1") }
        coVerify { manager.markNotificationRead("acct", "n1") }
        coVerify { manager.dismissNotification("acct", "n1") }
        coVerify { manager.approveSuggestion("acct", "s1") }
        coVerify { manager.dismissSuggestion("acct", "s1") }
        coVerify(exactly = 2) { engine.processPending() }
        coVerify(exactly = 2) { scheduler.ensurePeriodic() }
    }
}
