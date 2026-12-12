package com.keepsake.feature.sync

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keepsake.core.database.AppDatabase
import com.keepsake.core.database.SyncConflictEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SyncUiState(
    val status: SyncStatusView = SyncStatusView(),
    val conflicts: List<SyncConflictEntity> = emptyList(),
)

@HiltViewModel
class SyncViewModel @Inject constructor(
    database: AppDatabase,
    statuses: SyncStatusRepository,
    private val resolver: ConflictResolver,
    private val scheduler: SyncScheduler,
) : ViewModel() {

    val uiState = combine(statuses.observe(), database.syncConflictDao().observeOpen()) {
            status, conflicts ->
        SyncUiState(status, conflicts)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SyncUiState())

    fun syncNow() = scheduler.requestSync()

    fun keepLocal(id: String) = resolve { at -> resolver.keepLocal(id, at) }

    fun keepServer(id: String) = resolve { at -> resolver.keepServer(id, at) }

    private fun resolve(block: suspend (Long) -> Boolean) {
        viewModelScope.launch {
            if (block(System.currentTimeMillis())) scheduler.requestSync()
        }
    }
}
