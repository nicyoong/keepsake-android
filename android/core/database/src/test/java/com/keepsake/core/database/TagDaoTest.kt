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
internal class TagDaoTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }
    private val tags get() = db.tagDao()

    @After
    fun tearDown() = db.close()

    @Test
    fun `a tag keeps its display name and normalized name`() = runTest {
        tags.insert(tag("t2", "Receipts", "receipts"))

        val stored = tags.byId("t2")!!

        assertEquals("Receipts", stored.name)
        assertEquals("receipts", stored.normalizedName)
        assertEquals("LOCAL", stored.syncStatus)
    }

    @Test
    fun `tags are read alphabetically and ignore tombstones`() = runTest {
        tags.insert(tag("t2", "Receipts", "receipts"))
        tags.insert(tag("t1", "Lease", "lease"))
        tags.insert(tag("t3", "Old", "old").copy(deletedAt = 5_000L))

        assertEquals(listOf("t1", "t2"), tags.observeAll().first().map { it.id })
        assertEquals("t1", tags.findByNormalizedName("lease")?.id)
    }

    @Test
    fun `a normalized tag name is unique`() = runTest {
        tags.insert(tag("t2", "Receipts", "receipts"))

        val failure = runCatching { tags.insert(tag("t3", "RECEIPTS", "receipts")) }

        assertTrue(failure.exceptionOrNull() is SQLiteConstraintException)
    }
}

internal fun tag(id: String, name: String, normalized: String) = TagEntity(
    id = id,
    name = name,
    normalizedName = normalized,
    createdAt = 1_000L,
    updatedAt = 1_000L,
    deletedAt = null,
    syncStatus = "LOCAL",
    version = 1L,
)
