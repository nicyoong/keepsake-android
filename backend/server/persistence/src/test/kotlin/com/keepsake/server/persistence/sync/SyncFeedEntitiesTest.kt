package com.keepsake.server.persistence.sync

import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class SyncFeedEntitiesTest {

    @Test
    fun `an operation id is the account and operation pair`() {
        val account = UUID.randomUUID()
        val id = ProcessedOperationId(account, "op-1")
        assertEquals(account, id.accountId)
        assertEquals("op-1", id.operationId)
    }

    @Test
    fun `a change row starts undeleted`() {
        val row = ChangeLogJpaEntity()
        assertFalse(row.deleted)
        assertEquals("{}", row.payload)
    }
}
