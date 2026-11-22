package com.keepsake.domain.intelligence

/**
 * Recognizes named mentions in one document. Implementations are independent and may use
 * deterministic rules, an on-device model or a future structured extractor.
 */
interface EntityRecognizer {
    fun recognize(context: ExtractionContext): List<RecognizedEntity>
}
