package com.keepsake.feature.timeline

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.components.KeepsakeFilterChip
import com.keepsake.core.ui.components.KeepsakeSectionHeader
import com.keepsake.domain.timeline.EventCategory

/** Notification visibility and the reminder lead days per category. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineSettingsSheet(
    state: TimelineUiState,
    actions: TimelineActions,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpacingSm),
        ) {
            Text(text = "Reminders", style = MaterialTheme.typography.titleLarge)
            if (!state.notificationsAllowed) {
                Text(
                    text = "Notifications are off. Reminders stay in Keepsake and keep their state, " +
                        "but they cannot alert until notifications are allowed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = actions.requestNotifications) { Text("Allow notifications") }
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Show event details in notifications",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = state.showNotificationDetails,
                    onCheckedChange = actions.setShowDetails,
                )
            }
            Text(
                text = "When off, a notification says only that a reminder is due.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            KeepsakeSectionHeader(title = "Lead days by category")
            EventCategory.entries.filter { it.deadline }.forEach { category ->
                val enabled = category in state.policy.enabledCategories
                val leads = state.policy.leads[category].orEmpty()
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpacingXs)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = enabled,
                            onCheckedChange = { actions.setCategoryEnabled(category, it) },
                        )
                    }
                    if (enabled) {
                        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingXs)) {
                            listOf(1, 7, 14, 30).forEach { days ->
                                KeepsakeFilterChip(
                                    label = "${days}d",
                                    selected = days in leads,
                                    onClick = {
                                        actions.setCategoryLeads(
                                            category,
                                            if (days in leads) leads - days else leads + days,
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.padding(bottom = Dimens.SpacingXl),
            ) { Text("Done") }
        }
    }
}
