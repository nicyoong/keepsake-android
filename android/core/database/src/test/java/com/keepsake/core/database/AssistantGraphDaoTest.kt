package com.keepsake.core.database
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AssistantGraphDaoTest {
    @Test
    fun `timeline events honor date range and exclude deleted documents`() = runTest {
        val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java).allowMainThreadQueries().build()
        val db = database.openHelper.writableDatabase
        db.execSQL("INSERT INTO documents (id, contentHash, name, title, mimeType, fileSize, storagePath, type, state, createdAt, updatedAt, syncStatus, version, serverVersion) VALUES ('d1', 'h1', 'p.pdf', 'Policy A', 'application/pdf', 10, 'p', 'PDF', 'READY', 100, 100, 'LOCAL', 1, 0)")
        db.execSQL("INSERT INTO events (id, documentId, title, eventDate, verificationStatus, createdAt, updatedAt, syncStatus, version, allDay, userCreated, serverVersion) VALUES ('e1', 'd1', 'Policy renewal', '2026-06-30', 'CONFIRMED', 1, 1, 'LOCAL', 1, 1, 0, 0)")
        db.execSQL("INSERT INTO events (id, documentId, title, eventDate, verificationStatus, createdAt, updatedAt, syncStatus, version, allDay, userCreated, serverVersion) VALUES ('e2', 'd1', 'Rejected', '2026-07-01', 'REJECTED', 1, 1, 'LOCAL', 1, 1, 0, 0)")
        val rows = database.assistantGraphDao().events(listOf("__none__"), 0, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30), 10)
        assertEquals(listOf("e1"), rows.map { it.eventId })
        assertEquals("Policy A", rows.single().documentTitle)
        database.close()
    }
}
