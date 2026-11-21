package com.keepsake.domain.processing

import com.keepsake.core.model.DocType

/** How a stored document is read by the processing engine. */
enum class DocumentKind { PDF, IMAGE, UNSUPPORTED }

/** Maps a stored document type to its extraction strategy. */
object DocumentTypeDetector {
    fun kindOf(type: DocType): DocumentKind = when (type) {
        DocType.PDF -> DocumentKind.PDF
        DocType.IMG -> DocumentKind.IMAGE
        else -> DocumentKind.UNSUPPORTED
    }
}
