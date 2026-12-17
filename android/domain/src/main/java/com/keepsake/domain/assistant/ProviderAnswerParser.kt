package com.keepsake.domain.assistant

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class ProviderClaimDto(
    val text: String,
    val citationIds: List<String> = emptyList(),
    val confidence: String = "MEDIUM",
)

@Serializable
data class ProviderAnswerDto(
    val answer: String,
    val claims: List<ProviderClaimDto> = emptyList(),
    val missingInformation: List<String> = emptyList(),
    val followUps: List<String> = emptyList(),
)

/** Parses structured provider output. Malformed or ungrounded output returns null and is rejected. */
class ProviderAnswerParser(private val json: Json = Json { ignoreUnknownKeys = true; isLenient = false }) {
    fun parse(text: String, citations: List<CitationRef>): AssistantAnswer? {
        val dto = runCatching { json.decodeFromString<ProviderAnswerDto>(text) }.getOrNull() ?: return null
        if (dto.answer.isBlank() || dto.claims.isEmpty()) return null
        val known = citations.map { it.id }.toSet()
        if (dto.claims.any { it.text.isBlank() || it.citationIds.isEmpty() || it.citationIds.any { id -> id !in known } }) {
            return null
        }
        val claims = dto.claims.take(8).mapIndexed { index, claim ->
            Claim(
                id = "p${index + 1}",
                text = claim.text.take(300),
                citationIds = claim.citationIds.distinct(),
                confidence = confidenceOf(claim.confidence),
            )
        }
        return runCatching {
            AssistantAnswer(
                text = dto.answer.take(6000),
                status = AnswerStatus.GROUNDED,
                confidence = if (claims.all { it.confidence == AnswerConfidence.HIGH }) AnswerConfidence.HIGH else AnswerConfidence.MEDIUM,
                claims = claims,
                citations = citations,
                missingInformation = dto.missingInformation.take(5).map { it.take(200) },
                followUpSuggestions = dto.followUps.take(3).map { it.take(80) },
            )
        }.getOrNull()
    }

    private fun confidenceOf(raw: String): AnswerConfidence = when (raw.uppercase()) {
        "HIGH" -> AnswerConfidence.HIGH
        "LOW" -> AnswerConfidence.LOW
        else -> AnswerConfidence.MEDIUM
    }
}
