package com.keepsake.domain.assistant

/** Everything the answer generator may use. Evidence comes only from retrieval. */
data class GenerationInput(
    val accountId: String,
    val query: InterpretedQuery,
    val retrieval: RetrievalResult,
    val conflicts: List<EvidenceConflict> = emptyList(),
    val conversation: ConversationContext = ConversationContext(),
)

interface AnswerGenerator {
    suspend fun generate(input: GenerationInput): AssistantAnswer
}

/** Assigns stable citation ids in order of first use. */
class CitationSet {
    private val ids = LinkedHashMap<String, String>()
    val refs = mutableListOf<CitationRef>()

    fun idFor(item: EvidenceItem): String = ids.getOrPut(item.id) {
        val id = "c${refs.size + 1}"
        refs += EvidenceCitations.citation(id, item)
        id
    }

    fun marker(citationId: String): String = "[${citationId.removePrefix("c")}]"

    val count: Int get() = refs.size
}
