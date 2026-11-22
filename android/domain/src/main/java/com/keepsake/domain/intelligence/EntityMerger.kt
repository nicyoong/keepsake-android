package com.keepsake.domain.intelligence

/**
 * Merges recognizer output by exact kind and normalized name. Mentions are summed only
 * for that exact pair, so similar but different names stay separate.
 */
internal fun mergeEntities(candidates: List<RecognizedEntity>): List<RecognizedEntity> =
    candidates.filter { it.surface.isNotBlank() }
        .groupBy { it.kind to it.normalizedName }
        .map { (_, group) ->
            val first = group.first()
            first.copy(mentions = group.sumOf { it.mentions })
        }
        .sortedWith(compareBy({ it.kind.name }, { it.normalizedName }))
