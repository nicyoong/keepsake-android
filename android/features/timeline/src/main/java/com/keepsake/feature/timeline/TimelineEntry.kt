package com.keepsake.feature.timeline

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Binds the timeline view model to the screen and forwards document openings. */
@Composable
fun TimelineEntry(
    onOpenDocument: (documentId: String) -> Unit,
    openEventId: String? = null,
    modifier: Modifier = Modifier,
    viewModel: TimelineViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> viewModel.onNotificationPermissionResult(granted) }

    LaunchedEffect(Unit) { viewModel.refreshNotifications() }
    LaunchedEffect(openEventId) { viewModel.openEvent(openEventId) }

    LaunchedEffect(viewModel, onOpenDocument) {
        viewModel.events.collect { event ->
            when (event) {
                is TimelineUiEvent.OpenDocument -> onOpenDocument(event.documentId)
            }
        }
    }

    TimelineScreen(
        state = state,
        actions = TimelineActions(
            setMonth = viewModel::setMonth,
            selectDate = viewModel::selectDate,
            showMonth = viewModel::showMonth,
            setWindow = viewModel::setWindow,
            toggleCategory = viewModel::toggleCategory,
            toggleVerification = viewModel::toggleVerification,
            selectDocument = viewModel::setDocument,
            toggleCompleted = viewModel::toggleCompleted,
            clearFilters = viewModel::clearFilters,
            selectEvent = viewModel::select,
            openDocument = viewModel::openDocument,
            create = viewModel::startCreate,
            edit = viewModel::startEdit,
            updateEditor = viewModel::updateEditor,
            saveEditor = viewModel::saveEditor,
            cancelEditor = viewModel::cancelEditor,
            complete = viewModel::completeSelected,
            reopen = viewModel::reopenSelected,
            dismiss = viewModel::dismissSelected,
            confirm = viewModel::confirmSelected,
            reject = viewModel::rejectSelected,
            setReminderEnabled = viewModel::setReminderEnabled,
            setCategoryLeads = viewModel::setCategoryLeads,
            setCategoryEnabled = viewModel::setCategoryEnabled,
            setShowDetails = viewModel::setShowNotificationDetails,
            requestNotifications = {
                val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS,
                    ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    viewModel.onNotificationPermissionResult(true)
                } else {
                    permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            consumeMessage = viewModel::consumeMessage,
        ),
        modifier = modifier,
    )
}
