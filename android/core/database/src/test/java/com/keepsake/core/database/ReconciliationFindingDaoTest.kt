package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class ReconciliationFindingDaoTest {

    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).allowMainThreadQueries().build()
    }
    private val findings get() = db.reconciliationFindingDao()

    @After
    fun tearDown() = db.close()

    private fun finding(
        id: String = "a|b|total_amount|CONFLICTING_AMOUNT",
        kind: String = "CONFLICTING_AMOUNT",
        rightDocumentId: String = "b",
    ) = ReconciliationFindingEntity(
        id, kind, "total_amount", "Total differs", "a", "a:f:total_amount:1", "120.00", "EUR",
        rightDocumentId, "$rightDocumentId:f:total_amount:1", "130.00", "EUR", 1_000L,
    )

    @Test
    fun `a finding keeps both sides and is read from either document`() = runTest {
        db.documentDao().upsertAll(listOf(doc("a"), doc("b"), doc("c")))
        findings.upsertAll(
            listOf(
                finding(id = "a|b|x|SHARED_IDENTIFIER", kind = "SHARED_IDENTIFIER"),
                finding(id = "a|c|y|CONFLICTING_DATE", kind = "CONFLICTING_DATE", "c"),
            ),
        )
        val stored = findings.byId("a|b|x|SHARED_IDENTIFIER")!!
        assertEquals("a:f:total_amount:1", stored.leftFieldId)
        assertEquals("130.00", stored.rightValue)
        assertEquals(1, findings.observeForDocument("b").first().size)
        assertEquals(
            listOf("CONFLICTING_DATE", "SHARED_IDENTIFIER"),
            findings.observeForDocument("a").first().map { it.kind },
        )
    }
}
