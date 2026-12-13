package com.keepsake.feature.sync

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.keepsake.core.database.AppDatabase
import com.keepsake.core.database.SyncConflictEntity
import com.keepsake.core.database.SyncStateEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class SyncStatusRepositoryTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java,
        ).build()
    }
    private val repository by lazy { SyncStatusRepository(db) }

    @After
    fun tearDown() = db.close()

    @Test
    fun `an empty database reports that sync never ran`() = runTest {
        val status = repository.observe().first()
        assertEquals(SyncEngine.NEVER_SYNCED, status.state)
        assertNull(status.lastSuccessAt)
        assertEquals(0, status.pendingOperations)
        assertEquals(0, status.openConflicts)
        assertNull(status.errorCategory)
    }

    @Test
    fun `stored state and open conflicts are reported`() = runTest {
        db.syncStateDao().upsert(
            SyncStateEntity(
                state = SyncEngine.SYNCED,
                lastSuccessAt = 5_000L,
                lastErrorCategory = "offline",
            ),
        )
        db.syncConflictDao().insert(
            SyncConflictEntity(
                id = "c1", resourceType = "DOCUMENT", resourceId = "d1",
                localPayload = "{}", serverPayload = "{}",
                baseVersion = 1, serverVersion = 2, changedFields = "title", createdAt = 1L,
            ),
        )

        val status = repository.observe().first { it.state == SyncEngine.SYNCED }
        assertEquals(5_000L, status.lastSuccessAt)
        assertEquals(1, status.openConflicts)
        assertEquals("offline", status.errorCategory)
    }
}
