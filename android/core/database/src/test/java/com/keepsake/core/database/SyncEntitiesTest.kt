package com.keepsake.core.database

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SyncEntitiesTest {

    @Test
    fun `a new install has never synchronized`() {
        val state = SyncStateEntity()
        assertEquals("NEVER_SYNCED", state.state)
        assertNull(state.cursor)
    }

    @Test
    fun `a conflict starts open and a device starts active`() {
        val conflict = SyncConflictEntity(
            "c1", "DOCUMENT", "d1", "{}", "{}", 1, 2, "title", createdAt = 1,
        )
        assertEquals("OPEN", conflict.status)
        val device = DeviceRegistrationEntity("device", "account", "Pixel", "android", "1.0", 1)
        assertEquals(true, device.active)
    }
}
