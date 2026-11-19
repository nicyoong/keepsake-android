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
internal class DocumentVersionDaoTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }
    private val documents get() = db.documentDao()
    private val versions get() = db.documentVersionDao()

    @After
    fun tearDown() = db.close()

    @Test
    fun `versions are ordered newest first`() = runTest {
        documents.upsert(doc("d1"))
        versions.insert(version("v1", 1))
        versions.insert(version("v2", 2))
        assertEquals(listOf("v2", "v1"), versions.observeVersions("d1").first().map { it.id })
        assertEquals("v2", versions.latest("d1")?.id)
    }

    @Test
    fun `a version number is unique per document`() = runTest {
        documents.upsert(doc("d1"))
        versions.insert(version("v1", 1))

        val failure = runCatching { versions.insert(version("v2", 1)) }

        assertTrue(failure.exceptionOrNull() is SQLiteConstraintException)
        assertEquals(1, versions.count("d1"))
    }

    @Test
    fun `deleting a document removes its versions`() = runTest {
        documents.upsert(doc("d1"))
        versions.insert(version("v1", 1))

        documents.delete("d1")

        assertEquals(0, versions.count("d1"))
    }
}

private fun version(id: String, number: Int) = DocumentVersionEntity(
    id = id,
    documentId = "d1",
    versionNumber = number,
    contentHash = "hash-$number",
    storagePath = "/files/d1-$number.pdf",
    fileSize = 1_024L,
    note = null,
    createdAt = number * 1_000L,
)
