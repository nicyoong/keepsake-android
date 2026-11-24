package com.keepsake.core.database

import com.keepsake.domain.intelligence.DocumentIntelligence
import com.keepsake.domain.intelligence.ReviewStatus

internal class IntelligencePublisher(
    private val database: AppDatabase,
    private val analyses: DocumentAnalysisDao,
    private val fields: ExtractedFieldDao,
    private val events: EventDao,
    private val entities: EntityDao,
    private val links: DocumentEntityDao,
    private val runs: ExtractionRunDao,
    private val documents: DocumentDao,
    private val graph: GraphRelationshipPublisher,
) {
    suspend fun publish(result: DocumentIntelligence): Boolean {
        database.writeTransaction {
        val id = result.documentId
        val existing = analyses.byDocument(id)
        val userFields = fields.byDocument(id)
            .filter { it.status != ReviewStatus.MACHINE.name }.associateBy { it.id }
        val userEvents = events.byDocument(id)
            .filter { it.verificationStatus !in setOf("MACHINE", "UNVERIFIED") }.associateBy { it.id }
        val at = result.updatedAt
        fields.deleteMachineForDocument(id)
        fields.upsertAll(result.fields.filter { it.id !in userFields }.map { it.toEntity(at) })
        events.deleteMachineForDocument(id)
        result.events.filter { it.id !in userEvents }.forEach { event ->
            events.upsert(event.toEntity(id, result.category, result.extractionVersion, at))
            events.insertLinks(listOf(event.toLink(event.id, id, at)))
        }
        links.deleteForDocument(id)
        result.entities.forEach { publishRecognizedEntity(entities, links, id, it, at) }
        graph.publish(result, documents.byId(id)?.title ?: id, at)
        analyses.upsert(result.toEntity(existing))
        runs.upsert(
            ExtractionRunEntity(
                id = "$id:run:${result.extractionVersion}",
                documentId = id,
                extractionVersion = result.extractionVersion,
                extractorVersion = result.extractorVersion,
                status = "SUCCEEDED",
                fieldCount = result.fields.size,
                eventCount = result.events.size,
                entityCount = result.entities.size,
                errorCategory = null,
                startedAt = at,
                completedAt = at,
            ),
        )
        }
        return true
    }
}
