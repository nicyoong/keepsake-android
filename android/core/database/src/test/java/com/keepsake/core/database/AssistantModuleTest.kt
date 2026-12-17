package com.keepsake.core.database
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AssistantModuleTest {
    @Test
    fun `assistant module provides shared repository, policy and conversation wiring`() {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java).allowMainThreadQueries().build()
        val repository = AssistantModule.provideRoomAssistantRepository(db)
        assertSame(repository, AssistantModule.provideAssistantRepository(repository))
        assertSame(repository, AssistantModule.provideAssistantPolicyRepository(repository))
        assertNotNull(AssistantModule.provideConversationManager(repository)); assertNotNull(AssistantModule.providePolicyGuard(repository))
        assertNotNull(AssistantModule.provideAssistantEmbeddingIndexer(db))
        assertNotNull(AssistantModule.provideAssistantAccountScope(db))
        db.close()
    }
}
