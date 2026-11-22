package com.keepsake.domain.intelligence

/**
 * Extracts document metadata. A null category applies to every document; otherwise the
 * extractor runs only for its category. Extractors are independent and testable.
 */
interface MetadataExtractor {
    val category: DocumentCategory?
    fun extract(context: ExtractionContext): List<ExtractedField>
}
