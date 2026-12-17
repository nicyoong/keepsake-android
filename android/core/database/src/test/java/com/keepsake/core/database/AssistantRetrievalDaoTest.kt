package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AssistantRetrievalDaoTest {
    private lateinit var database: AppDatabase

    @Before fun setUp() { database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java).allowMainThreadQueries().build() }

    @Test
    fun `field and document queries exclude deleted rows and filter categories`() = runTest {
        val db = database.openHelper.writableDatabase
        db.execSQL("INSERT INTO documents (id, contentHash, name, title, mimeType, fileSize, storagePath, type, state, createdAt, updatedAt, syncStatus, version, serverVersion) VALUES ('d1', 'h1', 'p.pdf', 'Policy A', 'application/pdf', 10, 'p', 'PDF', 'READY', 100, 100, 'LOCAL', 2, 0)")
        db.execSQL("INSERT INTO documents (id, contentHash, name, title, mimeType, fileSize, storagePath, type, state, createdAt, updatedAt, syncStatus, version, serverVersion, deletedAt) VALUES ('d2', 'h2', 'x.pdf', 'Deleted', 'application/pdf', 10, 'p', 'PDF', 'READY', 100, 100, 'LOCAL', 1, 0, 200)")
        db.execSQL("INSERT INTO document_analysis (documentId, category, categoryConfidence, categoryMethod, categoryStatus, reviewRequired, issuesJson, extractorVersion, extractionVersion, createdAt, updatedAt) VALUES ('d1', 'INSURANCE', 'HIGH', 'RULE', 'MACHINE', 0, '[]', 'v1', 1, 1, 1)")
        db.execSQL("INSERT INTO extracted_fields (id, documentId, fieldName, label, sequence, value, normalizedValue, currency, confidence, method, status, pageNumber, chunkId, evidenceText, extractionVersion, createdAt, updatedAt) VALUES ('f1', 'd1', 'expiration_date', 'Expiration date', 0, '2026-06-30', '2026-06-30', NULL, 'HIGH', 'RULE', 'CONFIRMED', 2, 'c1', 'Expires on 2026-06-30', 1, 1, 1)")
        db.execSQL("INSERT INTO extracted_fields (id, documentId, fieldName, label, sequence, value, normalizedValue, currency, confidence, method, status, pageNumber, chunkId, evidenceText, extractionVersion, createdAt, updatedAt) VALUES ('f2', 'd2', 'expiration_date', 'Expiration date', 0, '2020-01-01', '2020-01-01', NULL, 'HIGH', 'RULE', 'MACHINE', 1, 'c2', 'old', 1, 1, 1)")
        val dao = database.assistantRetrievalDao()
        val rows = dao.fields(listOf("expiration_date"), 1, listOf("INSURANCE"), 1, listOf("__none__"), 0, 20)
        assertEquals(listOf("f1"), rows.map { it.fieldId })
        assertEquals("Policy A", rows.single().documentTitle); assertEquals(2, rows.single().documentVersion)
        assertEquals(0, dao.fields(listOf("expiration_date"), 1, listOf("INVOICE"), 1, listOf("__none__"), 0, 20).size); assertEquals(1, dao.documents(listOf("__none__"), 0, 20).size)
    }
}
