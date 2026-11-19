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
