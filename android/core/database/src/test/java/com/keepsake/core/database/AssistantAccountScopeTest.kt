package com.keepsake.core.database
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
class AssistantAccountScopeTest {
    private class FakeSyncStateDao(var state: SyncStateEntity?) : SyncStateDao {
        override fun observe(): Flow<SyncStateEntity?> = error("unused")
        override suspend fun get(): SyncStateEntity? = state
        override suspend fun upsert(state: SyncStateEntity) { this.state = state }
        override suspend fun markSuccess(cursor: String, at: Long, state: String): Int = error("unused")
        override suspend fun markState(state: String, category: String?): Int = error("unused")
    }
    @Test
    fun `missing or blank sync account falls back to local and rejects other accounts`() = runTest {
        val dao = FakeSyncStateDao(null)
        val scope = AssistantAccountScope(dao)
        assertEquals("local", scope.activeAccountId())
        assertTrue(scope.allows("local"))
        assertFalse(scope.allows("acct-b"))
        dao.state = SyncStateEntity(accountId = "acct-a")
        assertEquals("acct-a", scope.activeAccountId())
        assertTrue(scope.allows("acct-a"))
        assertFalse(scope.allows("local"))
        assertFalse(scope.allows("  "))
        val provider: com.keepsake.domain.assistant.AssistantAccountProvider = scope
        assertEquals("acct-a", provider.activeAccountId())
    }
}
