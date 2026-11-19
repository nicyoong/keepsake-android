package com.keepsake.domain

import com.keepsake.core.model.Document

interface DocumentRepository {
    suspend fun import(path: String): Document
    suspend fun list(): List<Document>
    suspend fun byId(id: String): Document?
}
