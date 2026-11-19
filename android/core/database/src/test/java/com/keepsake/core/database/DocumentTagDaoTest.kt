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
internal class DocumentTagDaoTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }
    private val tags get() = db.tagDao()

    @After
    fun tearDown() = db.close()

    private suspend fun seed() {
        db.documentDao().upsert(doc("d1"))
        tags.insert(tag("t2", "Receipts", "receipts"))
        tags.insert(tag("t1", "Lease", "lease"))
        tags.link(DocumentTagCrossRef("d1", "t1", 1_000L))
        tags.link(DocumentTagCrossRef("d1", "t2", 1_000L))
    }

    @Test
    fun `a tag link is stored once per document`() = runTest {
        seed()

        tags.link(DocumentTagCrossRef("d1", "t1", 2_000L))

        assertEquals(2, tags.countForDocument("d1"))
    }
}
