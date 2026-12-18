package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AutomationModuleTest {
    @Test
    fun `automation providers return room backed ports`() {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java).build()
        val dao = DatabaseModule.provideAutomationDao(db)
        assertTrue(DatabaseModule.provideAutomationStore(dao) is RoomAutomationStore)
        assertTrue(DatabaseModule.provideAutomationFactProvider(dao) is RoomAutomationFactProvider)
        db.close()
    }
}
