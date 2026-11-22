package com.keepsake.domain.intelligence

import com.keepsake.core.model.EntityKind

/**
 * Locations come from an address label or a written country name. Products come only
 * from an explicit product or item label, never from every line that contains a price.
 */
class LocationProductRecognizer : EntityRecognizer {
    override fun recognize(context: ExtractionContext): List<RecognizedEntity> {
        val entities = mutableListOf<RecognizedEntity>()
        LOCATION_LABELS.forEach { label ->
            context.index.labeled(label)?.let { line ->
                entities += entity(EntityKind.LOCATION, line.value, line.evidence, Confidence.HIGH)
            }
        }
        context.index.lines.forEach { line ->
            COUNTRIES.findAll(line.text).forEach { match ->
                entities += entity(
                    EntityKind.LOCATION,
                    match.value,
                    line.evidence(),
                    Confidence.MEDIUM,
                )
            }
        }
        PRODUCT_LABELS.forEach { label ->
            context.index.labeled(label)?.let { line ->
                entities += entity(EntityKind.PRODUCT, line.value, line.evidence, Confidence.HIGH)
            }
        }
        return entities.filter { it.surface.isNotBlank() }
            .distinctBy { it.kind to it.normalizedName }
    }

    private fun entity(
        kind: EntityKind,
        surface: String,
        evidence: Evidence,
        confidence: Confidence,
    ) = RecognizedEntity(
        kind = kind,
        surface = surface,
        normalizedName = EntityNormalizer.normalize(surface),
        confidence = confidence,
        evidence = evidence,
    )

    private companion object {
        val LOCATION_LABELS = listOf("address", "location", "venue", "place")
        val PRODUCT_LABELS = listOf("product", "product name", "item", "item description")
        val COUNTRIES = Regex(
            "(?i)\\b(?:Malaysia|Singapore|Indonesia|Thailand|Vietnam|Philippines|" +
                "Japan|China|India|Australia|New Zealand|United Kingdom|United States|" +
                "Canada|Germany|France|Netherlands|Switzerland|United Arab Emirates)\\b",
        )
    }
}
