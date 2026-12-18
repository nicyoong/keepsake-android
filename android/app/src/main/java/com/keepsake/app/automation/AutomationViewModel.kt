package com.keepsake.app.automation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AutomationUiState(
    val accountId: String = "",
    val rules: List<AutomationRule> = emptyList(),
    val reminders: List<AutomationReminder> = emptyList(),
    val notifications: List<AutomationNotification> = emptyList(),
    val suggestions: List<AutomationSuggestion> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AutomationViewModel @Inject constructor(
    private val manager: AutomationManager,
    private val store: AutomationStore,
    private val engine: AutomationEngine,
    private val accountProvider: AutomationAccountProvider,
    private val scheduler: AutomationWorkScheduler,
) : ViewModel() {
    private val accountId = MutableStateFlow("")
    val uiState: StateFlow<AutomationUiState> = accountId.filter { it.isNotBlank() }
        .flatMapLatest { id ->
            combine(
                store.observeRules(id), store.observeReminders(id),
                store.observeNotifications(id), store.observeSuggestions(id),
            ) { rules, reminders, notifications, suggestions ->
                AutomationUiState(id, rules, reminders, notifications, suggestions)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AutomationUiState())

    init {
        viewModelScope.launch {
            accountId.value = accountProvider.activeAccountId()
            scheduler.ensurePeriodic()
            runCatching { engine.processPending() }
        }
    }

    fun addTemplate(template: AutomationTemplate) = launchForAccount { id ->
        manager.saveRule(id, BuiltInAutomationTemplates.build(template, id, "rule:${UUID.randomUUID()}", System.currentTimeMillis()))
    }

    fun setRuleEnabled(rule: AutomationRule, enabled: Boolean) = launchForAccount { id -> manager.setRuleEnabled(id, rule.id, enabled) }
    fun deleteRule(rule: AutomationRule) = launchForAccount { id -> manager.deleteRule(id, rule.id) }
    fun completeReminder(reminder: AutomationReminder) = launchForAccount { id -> manager.completeReminder(id, reminder.id) }
    fun dismissReminder(reminder: AutomationReminder) = launchForAccount { id -> manager.dismissReminder(id, reminder.id) }
    fun markNotificationRead(item: AutomationNotification) = launchForAccount { id -> manager.markNotificationRead(id, item.id) }
    fun dismissNotification(item: AutomationNotification) = launchForAccount { id -> manager.dismissNotification(id, item.id) }
    fun approveSuggestion(item: AutomationSuggestion) = launchForAccount { id -> manager.approveSuggestion(id, item.id) }
    fun dismissSuggestion(item: AutomationSuggestion) = launchForAccount { id -> manager.dismissSuggestion(id, item.id) }

    fun processNow() {
        viewModelScope.launch {
            runCatching { engine.processPending() }
            scheduler.ensurePeriodic()
        }
    }

    private fun launchForAccount(block: suspend (String) -> Unit) {
        viewModelScope.launch {
            val id = accountId.value.ifBlank { accountProvider.activeAccountId().also { accountId.value = it } }
            runCatching { block(id) }
        }
    }
}
