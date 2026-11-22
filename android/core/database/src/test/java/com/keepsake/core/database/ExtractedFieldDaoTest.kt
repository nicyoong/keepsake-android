package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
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
internal class ExtractedFieldDaoTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).allowMainThreadQueries().build()
    }
    private val fields get() = db.extractedFieldDao()

    @After
    fun tearDown() = db.close()

    private fun field(
        id: String = "d1:f:total_amount:1",
        status: String = "MACHINE",
        value: String = "1250.00",
    ) = ExtractedFieldEntity(
        id, "d1", "total_amount", "Total amount", 1, value, value, "MYR", "HIGH", "PATTERN",
        status, 1, "d1:c0", 4, 20, "Total: RM 1,250.00", 1, 1_000L, 1_000L,
    )

    @Test
    fun `a field keeps its evidence and is observed in order`() = runTest {
        db.documentDao().upsert(doc("d1"))
        fields.upsertAll(listOf(field()))
        val stored = fields.observeByDocument("d1").first().single()
        assertEquals("MYR", stored.currency)
        assertEquals(1, stored.pageNumber)
        assertEquals("d1:c0", stored.chunkId)
        assertEquals("Total: RM 1,250.00", stored.evidenceText)
    }

    @Test
    fun `machine fields can be replaced while a confirmed field is kept`() = runTest {
        db.documentDao().upsert(doc("d1"))
        fields.upsertAll(
            listOf(
                field(),
                field(id = "d1:f:invoice_number:1", status = "CONFIRMED", value = "INV-1"),
            ),
        )
        fields.deleteMachineForDocument("d1")
        assertEquals(listOf("INV-1"), fields.byDocument("d1").map { it.value })
        assertEquals(1, fields.byDocument("d1").size)
    }

    @Test
    fun `a user edit changes the value and status`() = runTest {
        db.documentDao().upsert(doc("d1"))
        fields.upsertAll(listOf(field()))
        fields.updateValue("d1:f:total_amount:1", "EDITED", "1300.00", "1300.00", 2_000L)
        val stored = fields.byId("d1:f:total_amount:1")!!
        assertEquals("EDITED", stored.status)
        assertEquals("1300.00", stored.value)
        assertTrue(stored.updatedAt == 2_000L)
    }
}
