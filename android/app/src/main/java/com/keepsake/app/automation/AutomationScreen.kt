package com.keepsake.app.automation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.keepsake.domain.automation.AutomationTemplate
import com.keepsake.domain.automation.SuggestionStatus

data class AutomationActions(
    val addTemplate: (AutomationTemplate) -> Unit = {},
    val setRuleEnabled: (com.keepsake.domain.automation.AutomationRule, Boolean) -> Unit = { _, _ -> },
    val deleteRule: (com.keepsake.domain.automation.AutomationRule) -> Unit = {},
    val completeReminder: (com.keepsake.domain.automation.AutomationReminder) -> Unit = {},
    val dismissReminder: (com.keepsake.domain.automation.AutomationReminder) -> Unit = {},
    val markNotificationRead: (com.keepsake.domain.automation.AutomationNotification) -> Unit = {},
    val dismissNotification: (com.keepsake.domain.automation.AutomationNotification) -> Unit = {},
    val approveSuggestion: (com.keepsake.domain.automation.AutomationSuggestion) -> Unit = {},
    val dismissSuggestion: (com.keepsake.domain.automation.AutomationSuggestion) -> Unit = {},
    val processNow: () -> Unit = {},
    val requestNotifications: () -> Unit = {},
)

@Composable
fun AutomationScreen(state: AutomationUiState, actions: AutomationActions, modifier: Modifier = Modifier) {
    LazyColumn(modifier = modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Automation", style = MaterialTheme.typography.headlineSmall) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = actions.processNow) { Text("Run now") }
                OutlinedButton(onClick = actions.requestNotifications) { Text("Enable notifications") }
            }
        }
        item { Text("Add a rule", style = MaterialTheme.typography.titleMedium) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(
                    AutomationTemplate.INSURANCE_EXPIRATION to "Insurance expiration",
                    AutomationTemplate.INVOICE_DUE to "Invoice due",
                    AutomationTemplate.CONTRACT_RENEWAL to "Contract renewal",
                    AutomationTemplate.CONTRACT_CANCELLATION to "Contract cancellation",
                ).forEach { (template, label) ->
                    FilterChip(selected = false, onClick = { actions.addTemplate(template) }, label = { Text(label) })
                }
            }
        }
        item { Text("Your rules", style = MaterialTheme.typography.titleMedium) }
        if (state.rules.isEmpty()) item { Text("No rules yet. Add a template to start.") }
        items(state.rules, key = { it.id }) { rule ->
            Column(Modifier.fillMaxWidth()) {
                Text(rule.name, style = MaterialTheme.typography.titleSmall)
                Text(if (rule.enabled) "On" else "Paused")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { actions.setRuleEnabled(rule, !rule.enabled) }) { Text(if (rule.enabled) "Pause" else "Turn on") }
                    OutlinedButton(onClick = { actions.deleteRule(rule) }) { Text("Delete") }
                }
            }
        }
        item { Text("Suggestions", style = MaterialTheme.typography.titleMedium) }
        if (state.suggestions.none { it.status == SuggestionStatus.PENDING }) item { Text("No suggestions to review.") }
        items(state.suggestions.filter { it.status == SuggestionStatus.PENDING }, key = { it.id }) { item ->
            Column(Modifier.fillMaxWidth()) {
                Text("${item.template.name}: ${item.evidenceSummary}")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { actions.approveSuggestion(item) }) { Text("Approve") }
                    OutlinedButton(onClick = { actions.dismissSuggestion(item) }) { Text("Dismiss") }
                }
            }
        }
        item { Text("Reminders", style = MaterialTheme.typography.titleMedium) }
        if (state.reminders.isEmpty()) item { Text("No reminders yet.") }
        items(state.reminders, key = { it.id }) { reminder -> ReminderItem(reminder, actions) }
        item { Text("Notifications", style = MaterialTheme.typography.titleMedium) }
        if (state.notifications.isEmpty()) item { Text("No notifications yet.") }
        items(state.notifications, key = { it.id }) { item -> NotificationItem(item, actions) }
    }
}
