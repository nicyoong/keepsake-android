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
internal class RoomTagRepositoryTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }
    private val repository by lazy { RoomTagRepository(db, db.tagDao()) }

    @After
    fun tearDown() = db.close()

    @Test
    fun `creating the same tag twice reuses the stored record`() = runTest {
        val first = repository.createTag("  Lease ", "t1", 1_000L)
        val second = repository.createTag("LEASE", "t2", 2_000L)

        assertEquals("t1", first.id)
        assertEquals("t1", second.id)
        assertEquals("Lease", first.name)
        assertEquals(listOf("t1"), repository.observeTags().first().map { it.id })
    }

    @Test
    fun `tags are applied to and removed from documents`() = runTest {
        db.documentDao().upsert(doc("d1"))
        val tag = repository.createTag("Lease", "t1", 1_000L)

        repository.applyTag("d1", tag.id, 1_000L)
        assertEquals(listOf("t1"), repository.observeTagsForDocument("d1").first().map { it.id })

        assertTrue(repository.removeTag("d1", tag.id))
        assertEquals(0, repository.observeTagsForDocument("d1").first().size)
    }
}
