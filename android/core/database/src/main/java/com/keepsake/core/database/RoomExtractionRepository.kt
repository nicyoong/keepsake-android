package com.keepsake.core.database

import com.keepsake.domain.processing.ExtractionRepository
import com.keepsake.domain.processing.PageText
import com.keepsake.domain.processing.TextSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomExtractionRepository @Inject constructor(
    private val pages: ExtractedPageDao,
) : ExtractionRepository {

    override fun observePages(documentId: String): Flow<List<PageText>> =
        pages.observeByDocument(documentId).map { stored -> stored.map { it.toPageText() } }

    override suspend fun pages(documentId: String): List<PageText> =
        pages.byDocument(documentId).map { it.toPageText() }
}

private fun ExtractedPageEntity.toPageText() = PageText(
    pageNumber = pageNumber,
    text = text,
    source = TextSource.valueOf(source),
    confidence = confidence,
)
