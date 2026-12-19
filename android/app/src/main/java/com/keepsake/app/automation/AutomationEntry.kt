package com.keepsake.app.automation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun AutomationEntry(modifier: Modifier = Modifier, viewModel: AutomationViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { viewModel.processNow() }
    val actions = remember(viewModel) {
        AutomationActions(
            addTemplate = viewModel::addTemplate,
            setRuleEnabled = viewModel::setRuleEnabled,
            deleteRule = viewModel::deleteRule,
            completeReminder = viewModel::completeReminder,
            dismissReminder = viewModel::dismissReminder,
            markNotificationRead = viewModel::markNotificationRead,
            dismissNotification = viewModel::dismissNotification,
            approveSuggestion = viewModel::approveSuggestion,
            dismissSuggestion = viewModel::dismissSuggestion,
            processNow = viewModel::processNow,
            requestNotifications = {
                val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                if (granted) viewModel.processNow() else permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            },
        )
    }
    AutomationScreen(state = state, actions = actions, modifier = modifier)
}
