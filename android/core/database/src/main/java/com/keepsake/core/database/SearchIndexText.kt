package com.keepsake.core.database

import com.keepsake.domain.search.SnippetParser
import com.keepsake.domain.timeline.EventCategory

/**
 * Builds the derived text of one document metadata record. It is deliberately
 * plain text: the FTS tokenizer decides what a word is, and the snippet never
 * contains markup. Rejected fields and deleted entities are left out, and values
 * that were already masked (such as account numbers) stay masked.
 */
internal object SearchIndexText {
    fun textRecordId(documentId: String, chunkId: String): String = "$documentId:text:$chunkId"

    fun titleRecordId(documentId: String): String = "$documentId:title"

    fun filenameRecordId(documentId: String): String = "$documentId:filename"

    fun metadataRecordId(documentId: String): String = "$documentId:meta"

    /** The category is indexed by its readable label, and unknown values stay searchable. */
    private fun categoryLabel(raw: String): String =
        runCatching { EventCategory.valueOf(raw).label }.getOrDefault(raw)

    fun clean(text: String): String =
        text.replace(SnippetParser.OPEN.toString(), " ")
            .replace(SnippetParser.CLOSE.toString(), " ")
            .replace("\u0000", " ")

    fun metadata(
        fields: List<ExtractedFieldEntity>,
        entities: List<EntityRecord>,
        events: List<EventEntity>,
        tags: List<TagEntity>,
    ): String = buildList {
        val values = fields.filter { it.status != "REJECTED" }
        if (values.isNotEmpty()) {
            add(values.joinToString(separator = "\n") { "${it.label}: ${it.value}" })
        }
        if (entities.isNotEmpty()) {
            add(entities.joinToString(separator = "\n") { it.canonicalName })
        }
        if (events.isNotEmpty()) {
            add(events.joinToString(separator = "\n") { event ->
                listOfNotNull(
                    event.title,
                    event.category?.let(::categoryLabel),
                    event.eventDate?.toString(),
                    event.location,
                )
                    .filter { it.isNotBlank() }
                    .joinToString(separator = " ")
            })
        }
        if (tags.isNotEmpty()) {
            add(tags.joinToString(separator = "\n") { it.name })
        }
    }.joinToString(separator = "\n").let(::clean)
}
