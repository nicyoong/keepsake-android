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
internal class DocumentEntityDaoTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }
    private val links get() = db.documentEntityDao()

    @After
    fun tearDown() = db.close()

    private suspend fun seed() {
        db.documentDao().upsert(doc("d1"))
        db.entityDao().upsert(entity("e1"))
        links.upsert(DocumentEntityRelation("d1", "e1", 2, 0.8f, 1_000L))
    }

    @Test
    fun `entities are read through their document link`() = runTest {
        seed()

        assertEquals(listOf("e1"), links.observeEntitiesForDocument("d1").first().map { it.id })
        assertEquals(1, links.countForDocument("d1"))
    }

    @Test
    fun `deleting a document removes its entity links`() = runTest {
        seed()

        db.documentDao().delete("d1")

        assertEquals(0, links.countForDocument("d1"))
    }

    @Test
    fun `all links of a document can be cleared for reprocessing`() = runTest {
        seed()

        links.deleteForDocument("d1")

        assertEquals(0, links.countForDocument("d1"))
    }

    @Test
    fun `a link can be removed without deleting the entity`() = runTest {
        seed()

        links.unlink("d1", "e1")

        assertEquals(0, links.countForDocument("d1"))
        assertEquals("e1", db.entityDao().byId("e1")?.id)
    }
}
