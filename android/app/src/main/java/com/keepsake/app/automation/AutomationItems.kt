package com.keepsake.app.automation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.keepsake.domain.automation.AutomationNotification
import com.keepsake.domain.automation.AutomationReminder
import com.keepsake.domain.automation.NotificationStatus
import com.keepsake.domain.automation.ReminderStatus

@Composable
fun ReminderItem(reminder: AutomationReminder, actions: AutomationActions) {
    Column(Modifier.fillMaxWidth()) {
        Text(reminder.title)
        Text(reminder.status.name.lowercase())
        if (reminder.status in setOf(ReminderStatus.UPCOMING, ReminderStatus.DUE, ReminderStatus.OVERDUE)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { actions.completeReminder(reminder) }) { Text("Complete") }
                OutlinedButton(onClick = { actions.dismissReminder(reminder) }) { Text("Dismiss") }
            }
        }
    }
}

@Composable
fun NotificationItem(item: AutomationNotification, actions: AutomationActions) {
    Column(Modifier.fillMaxWidth()) {
        Text(item.title)
        Text(item.status.name.lowercase())
        if (item.status == NotificationStatus.DELIVERED || item.status == NotificationStatus.READ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (item.status == NotificationStatus.DELIVERED) {
                    Button(onClick = { actions.markNotificationRead(item) }) { Text("Mark read") }
                }
                OutlinedButton(onClick = { actions.dismissNotification(item) }) { Text("Dismiss") }
            }
        }
    }
}
