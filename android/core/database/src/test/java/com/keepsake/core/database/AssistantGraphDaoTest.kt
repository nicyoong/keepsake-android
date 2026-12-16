package com.keepsake.core.database
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AssistantGraphDaoTest {
    @Test
    fun `timeline events honor date range and exclude deleted documents`() = runTest {
        val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java).allowMainThreadQueries().build()
        val db = database.openHelper.writableDatabase
        db.execSQL("INSERT INTO documents (id, contentHash, name, title, mimeType, fileSize, storagePath, type, state, createdAt, updatedAt, syncStatus, version, serverVersion) VALUES ('d1', 'h1', 'p.pdf', 'Policy A', 'application/pdf', 10, 'p', 'PDF', 'READY', 100, 100, 'LOCAL', 1, 0)")
        db.execSQL("INSERT INTO events (id, documentId, title, eventDate, verificationStatus, createdAt, updatedAt, syncStatus, version, allDay, userCreated, serverVersion) VALUES ('e1', 'd1', 'Policy renewal', '2026-06-30', 'CONFIRMED', 1, 1, 'LOCAL', 1, 1, 0, 0)")
        db.execSQL("INSERT INTO events (id, documentId, title, eventDate, verificationStatus, createdAt, updatedAt, syncStatus, version, allDay, userCreated, serverVersion) VALUES ('e2', 'd1', 'Rejected', '2026-07-01', 'REJECTED', 1, 1, 'LOCAL', 1, 1, 0, 0)")
        val rows = database.assistantGraphDao().events(listOf("__none__"), 0, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30), 10)
        assertEquals(listOf("e1"), rows.map { it.eventId })
        assertEquals("Policy A", rows.single().documentTitle)
        db.execSQL("INSERT INTO entities (id, entityType, normalizedName, canonicalName, aliases, confidence, createdAt, updatedAt, syncStatus, version, serverVersion) VALUES ('n1', 'ORG', 'acme', 'Acme', '[]', 1.0, 1, 1, 'LOCAL', 1, 0)")
        db.execSQL("INSERT INTO document_entities (documentId, entityId, mentionCount, confidence, createdAt) VALUES ('d1', 'n1', 1, 1.0, 1)")
        val entities = database.assistantGraphDao().entities("%acme%", 10)
        assertEquals("Acme", entities.single().canonicalName)
        assertEquals("d1", entities.single().documentId)
        db.execSQL("INSERT INTO documents (id, contentHash, name, title, mimeType, fileSize, storagePath, type, state, createdAt, updatedAt, syncStatus, version, serverVersion) VALUES ('d2', 'h2', 'q.pdf', 'Invoice B', 'application/pdf', 10, 'p', 'PDF', 'READY', 100, 100, 'LOCAL', 1, 0)")
        db.execSQL("INSERT INTO reconciliation_findings (id, kind, fieldName, message, leftDocumentId, leftFieldId, leftValue, leftCurrency, rightDocumentId, rightFieldId, rightValue, rightCurrency, createdAt) VALUES ('f1', 'CONFLICTING_AMOUNT', 'total_amount', 'differs', 'd1', 'l1', '100.00', 'USD', 'd2', 'r1', '120.00', 'USD', 1)")
        val findings = database.assistantGraphDao().findings(listOf("d1"), 1, 10)
        assertEquals("f1", findings.single().findingId)
        assertEquals("Invoice B", findings.single().rightTitle)
        database.close()
    }
}
