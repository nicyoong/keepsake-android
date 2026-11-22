package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class DocumentAnalysisDaoTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }
    private val analyses get() = db.documentAnalysisDao()

    @After
    fun tearDown() = db.close()

    private fun analysis(category: String = "INVOICE") = DocumentAnalysisEntity(
        documentId = "d1",
        category = category,
        categoryConfidence = "HIGH",
        categoryMethod = "RULE",
        categoryStatus = "MACHINE",
        reviewRequired = true,
        issuesJson = "[]",
        extractorVersion = "intelligence-1",
        extractionVersion = 1,
        createdAt = 1_000L,
        updatedAt = 1_000L,
    )

    @Test
    fun `an analysis is stored and observed`() = runTest {
        db.documentDao().upsert(doc("d1"))
        analyses.upsert(analysis())
        val stored = analyses.observeByDocument("d1").first()!!
        assertEquals("INVOICE", stored.category)
        assertEquals("intelligence-1", stored.extractorVersion)
        assertEquals(1, stored.extractionVersion)
    }

    @Test
    fun `a user category is stored as corrected and no longer needs review`() = runTest {
        db.documentDao().upsert(doc("d1"))
        analyses.upsert(analysis())
        analyses.updateCategory("d1", "RECEIPT", "CORRECTED", 2_000L)
        val stored = analyses.byDocument("d1")!!
        assertEquals("RECEIPT", stored.category)
        assertEquals("USER", stored.categoryMethod)
        assertEquals(false, stored.reviewRequired)
        assertEquals(2_000L, stored.updatedAt)
    }

    @Test
    fun `a missing analysis reports null`() = runTest {
        assertNull(analyses.byDocument("missing"))
    }
}
