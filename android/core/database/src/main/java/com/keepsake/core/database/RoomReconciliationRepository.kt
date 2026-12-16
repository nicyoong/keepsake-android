package com.keepsake.core.database

import com.keepsake.domain.intelligence.ReconciliationFinding
import com.keepsake.domain.intelligence.ReconciliationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Stores findings as they are found. Reading them back never changes a stored field. */
class RoomReconciliationRepository(
    private val database: AppDatabase,
    private val now: () -> Long = System::currentTimeMillis,
) : ReconciliationRepository {
    private val dao = database.reconciliationFindingDao()

    override suspend fun replacePair(
        firstDocumentId: String,
        secondDocumentId: String,
        findings: List<ReconciliationFinding>,
    ): Int {
        val at = now()
        database.writeTransaction {
            dao.deletePair(firstDocumentId, secondDocumentId)
            if (findings.isNotEmpty()) dao.upsertAll(findings.map { it.toEntity(at) })
        }
        return findings.size
    }

    override fun observeForDocument(documentId: String): Flow<List<ReconciliationFinding>> =
        dao.observeForDocument(documentId).map { rows -> rows.map { it.toDomain() } }
}
