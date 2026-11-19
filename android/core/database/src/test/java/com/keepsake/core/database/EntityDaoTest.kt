package com.keepsake.core.database

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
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
        entities.upsert(entity("e1"))
        val stored = entities.byId("e1")!!

        assertEquals("PERSON", stored.entityType)
        assertEquals("ada lovelace", stored.normalizedName)
        assertEquals("[\"Ada Lovelace\"]", stored.aliases)
        assertEquals(0.9f, stored.confidence)
    }

    @Test
    fun `a normalized name is unique per entity type`() = runTest {
        entities.upsert(entity("e1"))

        val failure = runCatching { entities.upsert(entity("e2")) }

        assertTrue(failure.exceptionOrNull() is SQLiteConstraintException)
    }

    @Test
    fun `type queries hide deleted entities`() = runTest {
        entities.upsert(entity("e1"))
        entities.upsert(
            entity("e2").copy(normalizedName = "grace hopper", deletedAt = 5_000L),
        )

        assertEquals(listOf("e1"), entities.observeByType("PERSON").first().map { it.id })
        assertEquals("e1", entities.findByNormalizedName("PERSON", "ada lovelace")?.id)
    }
}

internal fun entity(id: String) = EntityRecord(
    id = id,
    entityType = "PERSON",
    normalizedName = "ada lovelace",
    canonicalName = "Ada Lovelace",
    aliases = "[\"Ada Lovelace\"]",
    confidence = 0.9f,
    metadata = null,
    createdAt = 1_000L,
    updatedAt = 1_000L,
    deletedAt = null,
    syncStatus = "LOCAL",
    version = 1L,
)
