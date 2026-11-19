package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class RelationshipDaoTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }
    private val relationships get() = db.relationshipDao()

    @After
    fun tearDown() = db.close()

    @Test
    fun `a relationship keeps its endpoints, type and confidence`() = runTest {
        db.documentDao().upsert(doc("d1"))

        relationships.upsert(
            RelationshipEntity("r1", "e1", "e2", "d1", "works_at", 0.7f, 1_000L, 1_000L, "LOCAL", 1L),
        )

        val stored = relationships.byId("r1")!!

        assertEquals("e1", stored.sourceEntityId)
        assertEquals("e2", stored.targetEntityId)
        assertEquals("works_at", stored.relationType)
        assertEquals(0.7f, stored.confidence)
    }
}
