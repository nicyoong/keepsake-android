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
internal class EntityDaoTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }
    private val entities get() = db.entityDao()

    @After
    fun tearDown() = db.close()

    @Test
    fun `an entity keeps its normalized identity and metadata`() = runTest {
        entities.upsert(
            EntityRecord("e1", "PERSON", "ada lovelace", "Ada Lovelace", "[\"Ada Lovelace\"]", 0.9f, null, 1_000L, 1_000L, null, "LOCAL", 1L),
        )
        val stored = entities.byId("e1")!!

        assertEquals("PERSON", stored.entityType)
        assertEquals("ada lovelace", stored.normalizedName)
        assertEquals("[\"Ada Lovelace\"]", stored.aliases)
        assertEquals(0.9f, stored.confidence)
    }
}
