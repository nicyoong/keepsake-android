package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.keepsake.domain.intelligence.FieldReference
import com.keepsake.domain.intelligence.IssueSeverity
import com.keepsake.domain.intelligence.ReconciliationFinding
import com.keepsake.domain.intelligence.ReconciliationKind
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class RoomReconciliationRepositoryTest {

    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).allowMainThreadQueries().build()
    }
    private val repository get() = RoomReconciliationRepository(db) { 7L }

    @After
    fun tearDown() = db.close()

    private fun finding(
        kind: ReconciliationKind = ReconciliationKind.CONFLICTING_AMOUNT,
        fieldName: String = "total_amount",
        leftDocumentId: String = "a",
        rightDocumentId: String = "b",
    ) = ReconciliationFinding(
        kind = kind,
        severity = IssueSeverity.REVIEW,
        fieldName = fieldName,
        message = "Total differs: 120.00 and 130.00",
        left = FieldReference(
            leftDocumentId,
            "$leftDocumentId:f:$fieldName:1",
            fieldName,
            "Total",
            "120.00",
            "EUR",
        ),
        right = FieldReference(
            rightDocumentId,
            "$rightDocumentId:f:$fieldName:1",
            fieldName,
            "Total",
            "130.00",
            "EUR",
        ),
    )

    @Test
    fun `a recorded finding is read back from both documents`() = runTest {
        db.documentDao().upsertAll(listOf(doc("a"), doc("b")))
        assertEquals(1, repository.replacePair("a", "b", listOf(finding())))
        val stored = repository.observeForDocument("a").first().single()
        assertEquals(ReconciliationKind.CONFLICTING_AMOUNT, stored.kind)
        assertEquals(IssueSeverity.REVIEW, stored.severity)
        assertEquals("130.00", stored.right.value)
        assertEquals("b:f:total_amount:1", stored.right.fieldId)
        assertEquals(1, repository.observeForDocument("b").first().size)
    }

    @Test
    fun `nothing is stored when no finding is given`() = runTest {
        assertEquals(0, repository.replacePair("a", "b", emptyList()))
        assertTrue(repository.observeForDocument("a").first().isEmpty())
    }
}
