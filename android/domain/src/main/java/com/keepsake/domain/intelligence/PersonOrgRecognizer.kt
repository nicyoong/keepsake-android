package com.keepsake.domain.intelligence

import com.keepsake.core.model.EntityKind

/**
 * People come only from explicit person labels. Organizations come from organization
 * labels or a legal suffix, which avoids treating every labelled name as a person.
 */
class PersonOrgRecognizer : EntityRecognizer {
    override fun recognize(context: ExtractionContext): List<RecognizedEntity> {
        val entities = mutableListOf<RecognizedEntity>()
        PersonOrgRules.personLabels.forEach { label ->
            context.index.labeled(label)
                ?.takeIf { !PersonOrgRules.orgSuffix.containsMatchIn(it.value) }
                ?.let { entities += entity(EntityKind.PERSON, it.value, it.evidence, Confidence.HIGH) }
        }
        PersonOrgRules.orgLabels.forEach { label ->
            context.index.labeled(label)?.let {
                entities += entity(EntityKind.ORG, it.value, it.evidence, Confidence.HIGH)
            }
        }
        context.index.lines.forEach { line ->
            PersonOrgRules.orgSuffix.findAll(line.text).forEach { match ->
                entities += entity(EntityKind.ORG, match.value.trim(), line.evidence(), Confidence.MEDIUM)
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
}
