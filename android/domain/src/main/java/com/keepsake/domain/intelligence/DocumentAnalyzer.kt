package com.keepsake.domain.intelligence

import com.keepsake.core.model.Chunk

/**
 * Runs classification, extraction, validation, events and entity recognition over the
 * chunk text. Everything stays local and the result is fully built before persistence.
 */
class DocumentAnalyzer(
    private val classifier: DocumentClassifier = RuleBasedClassifier(),
    private val extractors: List<MetadataExtractor> = IntelligenceComponents.extractors(),
    private val recognizers: List<EntityRecognizer> = IntelligenceComponents.recognizers(),
    private val now: () -> Long = System::currentTimeMillis,
) {
    fun analyze(
        documentId: String,
        chunks: List<Chunk>,
        fileName: String = "",
        dateOrder: DateOrder = DateOrder.UNKNOWN,
        extractionVersion: Int = 1,
    ): DocumentIntelligence {
        val text = chunks.sortedBy { it.seq }.joinToString("\n") { it.text }
        val classification = classifier.classify(ClassificationInput(text, fileName))
        val context = ExtractionContext(
            documentId, TextIndex.of(chunks), classification.category, dateOrder, extractionVersion,
        )
        val fields = assignFieldSequence(
            documentId,
            extractors.filter { it.category == null || it.category == classification.category }
                .flatMap { it.extract(context) },
        )
        val validation = IntelligenceValidator.validate(classification.category, fields)
        val issues = validation.issues + classificationIssues(classification)
        return DocumentIntelligence(
            documentId = documentId,
            category = classification.category,
            categoryConfidence = classification.confidence,
            categoryMethod = classification.method,
            reviewRequired = classification.reviewRequired,
            fields = validation.fields,
            events = EventExtractor.extract(documentId, classification.category, validation.fields),
            entities = mergeEntities(recognizers.flatMap { it.recognize(context) }),
            issues = issues,
            extractorVersion = EXTRACTOR_VERSION,
            extractionVersion = extractionVersion,
            updatedAt = now(),
        )
    }

    companion object {
        const val EXTRACTOR_VERSION = "intelligence-1"
    }
}
