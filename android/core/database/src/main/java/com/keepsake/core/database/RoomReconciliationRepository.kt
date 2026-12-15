package com.keepsake.core.database

import com.keepsake.domain.intelligence.ReconciliationFinding
import com.keepsake.domain.intelligence.ReconciliationRepository

/** Stores findings as they are found. Reading them back never changes a stored field. */
class RoomReconciliationRepository(
    private val dao: ReconciliationFindingDao,
    private val now: () -> Long = System::currentTimeMillis,
) : ReconciliationRepository {

    override suspend fun record(findings: List<ReconciliationFinding>): Int {
        if (findings.isEmpty()) return 0
        val at = now()
        dao.upsertAll(findings.map { it.toEntity(at) })
        return findings.size
    }

    override suspend fun forDocument(documentId: String): List<ReconciliationFinding> =
        dao.forDocument(documentId).map { it.toDomain() }
}
