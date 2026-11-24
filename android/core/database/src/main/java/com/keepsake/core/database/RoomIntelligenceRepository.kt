package com.keepsake.core.database
import com.keepsake.domain.intelligence.DocumentIntelligence
import com.keepsake.domain.intelligence.IntelligenceRepository
import com.keepsake.domain.search.DocumentIndexer
import com.keepsake.domain.search.NoDocumentIndexer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton
@Singleton
class RoomIntelligenceRepository @Inject constructor(
    database: AppDatabase,
    private val analyses: DocumentAnalysisDao,
    private val fields: ExtractedFieldDao,
    private val events: EventDao,
    private val entities: EntityDao,
    private val links: DocumentEntityDao,
    private val runs: ExtractionRunDao,
    private val index: DocumentIndexer = NoDocumentIndexer,
) : IntelligenceRepository {
    private val publisher = IntelligencePublisher(
        database,
        analyses,
        fields,
        events,
        entities,
        links,
        runs,
        database.documentDao(),
        GraphRelationshipPublisher(database.graphRelationshipDao(), entities, links),
    )
    override fun observe(documentId: String): Flow<DocumentIntelligence?> = combine(
        analyses.observeByDocument(documentId),
        fields.observeByDocument(documentId),
        events.observeForDocument(documentId),
        links.observeEntitiesForDocument(documentId),
    ) { analysis, storedFields, storedEvents, storedEntities ->
        analysis?.toDomain(
            storedFields.map { it.toDomain() },
            storedEvents.map { it.toDomain() },
            storedEntities.map { it.toDomain() },
        )
    }
    override suspend fun latestVersion(documentId: String): Int =
        runs.latestVersion(documentId) ?: 0
    override suspend fun publish(result: DocumentIntelligence): Boolean {
        val published = publisher.publish(result)
        if (published) index.reindex(result.documentId)
        return published
    }
    override suspend fun recordFailure(
        documentId: String,
        version: Int,
        extractorVersion: String,
        error: String,
        at: Long,
    ): Boolean = runCatching {
        runs.upsert(
            ExtractionRunEntity(
                id = "$documentId:run:$version",
                documentId = documentId,
                extractionVersion = version,
                extractorVersion = extractorVersion,
                status = "FAILED",
                fieldCount = 0,
                eventCount = 0,
                entityCount = 0,
                errorCategory = error,
                startedAt = at,
                completedAt = at,
            ),
        )
    }.isSuccess
}
