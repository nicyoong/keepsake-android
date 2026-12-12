package com.keepsake.feature.sync

import com.keepsake.core.database.AppDatabase
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Everything the status card may show. It never contains a server exception message. */
data class SyncStatusView(
    val state: String = SyncEngine.NEVER_SYNCED,
    val lastSuccessAt: Long? = null,
    val pendingOperations: Int = 0,
    val openConflicts: Int = 0,
    val errorCategory: String? = null,
)

@Singleton
class SyncStatusRepository @Inject constructor(private val database: AppDatabase) {

    fun observe(): Flow<SyncStatusView> = combine(
        database.syncStateDao().observe(),
        database.syncOperationDao().observeUnfinishedCount(),
        database.syncConflictDao().observeOpenCount(),
    ) { state, pending, conflicts ->
        SyncStatusView(
            state = state?.state ?: SyncEngine.NEVER_SYNCED,
            lastSuccessAt = state?.lastSuccessAt,
            pendingOperations = pending,
            openConflicts = conflicts,
            errorCategory = state?.lastErrorCategory,
        )
    }
}
