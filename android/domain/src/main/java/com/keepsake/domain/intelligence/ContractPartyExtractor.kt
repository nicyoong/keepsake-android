package com.keepsake.domain.intelligence

/** Extracts the parties named between or after a party label. */
class ContractPartyExtractor : MetadataExtractor {
    override val category: DocumentCategory? = DocumentCategory.CONTRACT

    override fun extract(context: ExtractionContext): List<ExtractedField> {
        val fields = mutableListOf<ExtractedField>()
        context.index.lines.forEach { line ->
            PARTIES.findAll(line.text).forEach { match ->
                listOf(match.groupValues[1], match.groupValues[2]).forEach { party ->
                    if (party.isNotBlank()) {
                        fields += context.field(
                            FieldNames.PARTY,
                            party.trim(),
                            Confidence.HIGH,
                            evidence = line.evidence(),
                        )
                    }
                }
            }
        }
        context.index.labeled("party", "parties")?.let { line ->
            fields += context.field(
                FieldNames.PARTY,
                line.value,
                Confidence.MEDIUM,
                evidence = line.evidence,
            )
        }
        return fields
    }

    private companion object {
        val PARTIES = Regex(
            "(?i)\\bbetween\\s+(.{2,80}?)\\s+and\\s+(.{2,80}?)(?:[.,]|$)",
        )
    }
}
