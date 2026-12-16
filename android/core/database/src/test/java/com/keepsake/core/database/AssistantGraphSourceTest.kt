package com.keepsake.core.database
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.keepsake.domain.assistant.EntityEvidenceQuery
import com.keepsake.domain.assistant.TimelineEvidenceQuery
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AssistantGraphSourceTest {
    private fun seed(db: androidx.sqlite.db.SupportSQLiteDatabase, id: String, title: String) = db.execSQL("INSERT INTO documents (id, contentHash, name, title, mimeType, fileSize, storagePath, type, state, createdAt, updatedAt, syncStatus, version, serverVersion) VALUES ('$id', 'h$id', '$id.pdf', '$title', 'application/pdf', 10, 'p', 'PDF', 'READY', 100, 100, 'LOCAL', 1, 0)")
    @Test
    fun `graph source isolates timeline events and entity mentions by account`() = runTest {
        val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java).allowMainThreadQueries().build()
        val db = database.openHelper.writableDatabase
        seed(db, "d1", "Policy A")
        db.execSQL("INSERT INTO events (id, documentId, title, eventDate, verificationStatus, createdAt, updatedAt, syncStatus, version, allDay, userCreated, serverVersion) VALUES ('e1', 'd1', 'Renewal', '2026-06-30', 'CONFIRMED', 1, 1, 'LOCAL', 1, 1, 0, 0)")
        db.execSQL("INSERT INTO entities (id, entityType, normalizedName, canonicalName, aliases, confidence, createdAt, updatedAt, syncStatus, version, serverVersion) VALUES ('n1', 'ORG', 'acme', 'Acme', '[]', 1.0, 1, 1, 'LOCAL', 1, 0)")
        db.execSQL("INSERT INTO document_entities (documentId, entityId, mentionCount, confidence, createdAt) VALUES ('d1', 'n1', 1, 1.0, 1)")
        database.syncStateDao().upsert(SyncStateEntity(accountId = "acct-a"))
        val source = AssistantGraphSource(database.assistantGraphDao(), AssistantAccountScope(database.syncStateDao()))
        val events = source.timeline("acct-a", TimelineEvidenceQuery(from = LocalDate.of(2026, 6, 1), limit = 5), emptySet())
        assertEquals("event:e1", events.single().id)
        assertEquals(com.keepsake.domain.assistant.EvidenceSourceType.USER_CONFIRMED, events.single().sourceType)
        assertTrue(source.timeline("acct-b", TimelineEvidenceQuery(limit = 5), emptySet()).isEmpty()); assertTrue(source.timeline("acct-a", TimelineEvidenceQuery(limit = 5), setOf("d1")).isEmpty())
        val mentions = source.entities("acct-a", EntityEvidenceQuery("Acme", 5), emptySet())
        assertEquals("entity:n1:d1", mentions.single().id)
        assertTrue(source.entities("acct-a", EntityEvidenceQuery("Acme", 5), setOf("d1")).isEmpty())
        assertTrue(source.entities("acct-a", EntityEvidenceQuery("%", 5), emptySet()).isEmpty())
        seed(db, "d2", "Invoice B")
        db.execSQL("INSERT INTO reconciliation_findings (id, kind, fieldName, message, leftDocumentId, leftFieldId, leftValue, leftCurrency, rightDocumentId, rightFieldId, rightValue, rightCurrency, createdAt) VALUES ('f1', 'CONFLICTING_AMOUNT', 'total_amount', 'differs', 'd1', 'l1', '100.00', 'USD', 'd2', 'r1', '120.00', 'USD', 1)")
        val conflictItems = source.conflicts("acct-a", com.keepsake.domain.assistant.ConflictEvidenceQuery(setOf("d1")), emptySet())
        assertEquals(2, conflictItems.size)
        assertEquals(1, com.keepsake.domain.assistant.ConflictDetector().detect(conflictItems).size)
        assertTrue(source.conflicts("acct-b", com.keepsake.domain.assistant.ConflictEvidenceQuery(setOf("d1")), emptySet()).isEmpty())
        database.close()
    }
}
