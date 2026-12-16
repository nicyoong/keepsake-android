package com.keepsake.core.database
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.keepsake.domain.assistant.AmountFilter
import com.keepsake.domain.assistant.AmountOperator
import com.keepsake.domain.assistant.FieldEvidenceQuery
import java.math.BigDecimal
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AssistantStructuredSourceTest {
    private fun doc(db: androidx.sqlite.db.SupportSQLiteDatabase, id: String, title: String, at: Long) = db.execSQL("INSERT INTO documents (id, contentHash, name, title, mimeType, fileSize, storagePath, type, state, createdAt, updatedAt, syncStatus, version, serverVersion) VALUES ('$id', 'h$id', '$id.pdf', '$title', 'application/pdf', 10, 'p', 'PDF', 'READY', $at, $at, 'LOCAL', 1, 0)")
    private fun field(db: androidx.sqlite.db.SupportSQLiteDatabase, id: String, doc: String, name: String, value: String, currency: String?) = db.execSQL("INSERT INTO extracted_fields (id, documentId, fieldName, label, sequence, value, normalizedValue, currency, confidence, method, status, pageNumber, evidenceText, extractionVersion, createdAt, updatedAt) VALUES ('$id', '$doc', '$name', '$name', 0, '$value', '$value', ${currency?.let { "'$it'" } ?: "NULL"}, 'HIGH', 'RULE', 'MACHINE', 1, 'line', 1, 1, 1)")
    @Test
    fun `structured source enforces account, exclusions, latest only and amount filters`() = runTest {
        val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java).allowMainThreadQueries().build()
        val db = database.openHelper.writableDatabase
        doc(db, "d1", "Invoice A", 100L); doc(db, "d2", "Invoice B", 200L)
        field(db, "f1", "d1", "total_amount", "100.00", "USD"); field(db, "f2", "d2", "total_amount", "250.00", "USD")
        database.syncStateDao().upsert(SyncStateEntity(accountId = "acct-a"))
        val source = AssistantStructuredSource(database.assistantRetrievalDao(), AssistantAccountScope(database.syncStateDao()))
        val query = FieldEvidenceQuery(fieldNames = setOf("total_amount"))
        assertTrue(source.fields("acct-b", query, emptySet()).isEmpty())
        assertEquals(listOf("f1", "f2"), source.fields("acct-a", query, emptySet()).mapNotNull { it.fieldId }.sorted())
        assertEquals(listOf("f2"), source.fields("acct-a", query.copy(latestOnly = true), emptySet()).mapNotNull { it.fieldId })
        val amount = AmountFilter(AmountOperator.AT_LEAST, BigDecimal("200"), "USD")
        assertEquals(listOf("f2"), source.fields("acct-a", query.copy(amount = amount), emptySet()).mapNotNull { it.fieldId })
        assertEquals(listOf("f1"), source.fields("acct-a", query, setOf("d2")).mapNotNull { it.fieldId })
        assertEquals(1, source.documents("acct-a", listOf("d1", "d2"), setOf("d2"), 10).size)
        database.close()
    }
}
