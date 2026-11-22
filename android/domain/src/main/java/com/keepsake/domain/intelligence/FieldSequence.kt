package com.keepsake.domain.intelligence

/** Removes exact repeats, then numbers each occurrence of a field from one. */
internal fun assignFieldSequence(
    documentId: String,
    fields: List<ExtractedField>,
): List<ExtractedField> = fields
    .groupBy { it.name }
    .toSortedMap()
    .flatMap { (name, group) ->
        group.distinctBy { it.normalizedValue }
            .mapIndexed { index, field ->
                field.copy(
                    id = ExtractedField.idFor(documentId, name, index + 1),
                    sequence = index + 1,
                )
            }
    }
