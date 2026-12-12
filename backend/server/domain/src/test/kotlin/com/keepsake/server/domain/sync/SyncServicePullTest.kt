package com.keepsake.server.domain.sync

import com.keepsake.server.common.ForbiddenException
import io.mockk.every
import io.mockk.mockk
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SyncServicePullTest {
    private val owner = UUID.randomUUID()
    private val device = UUID.randomUUID()
    private val codec = SyncCursorCodec("test-cursor-secret")

    private class Devices(private val device: Device) : DeviceRepository {
        override fun findById(id: UUID) = device.takeIf { it.id == id }
        override fun findAll(accountId: UUID) = listOf(device).filter { it.accountId == accountId }
        override fun save(device: Device) = device
    }

    private fun service(store: SyncStore) = SyncService(
        store,
        DeviceService(Devices(Device(device, owner, "Pixel", "android", "1.0", Instant.EPOCH))),
        InlineTransactions,
        codec,
    ) { Instant.EPOCH }

    @Test
    fun `pages carry a signed cursor and report more data`() {
        val store = mockk<SyncStore>()
        every { store.latestSequence(owner) } returns 5L
        every { store.changes(owner, 0L, 2) } returns listOf(change(1L), change(2L))
        val page = service(store).pull(owner, "", 1)
        assertEquals(1, page.changes.size)
        assertTrue(page.hasMore)
        assertEquals(1L, codec.decode(page.nextCursor, owner))
    }

    @Test
    fun `an empty page keeps the cursor and does not claim more data`() {
        val store = mockk<SyncStore>()
        every { store.latestSequence(owner) } returns 3L
        every { store.changes(owner, 3L, 51) } returns emptyList()
        val cursor = codec.encode(owner, 3L)
        val page = service(store).pull(owner, cursor)
        assertTrue(page.changes.isEmpty())
        assertFalse(page.hasMore)
        assertEquals(3L, codec.decode(page.nextCursor, owner))
    }

    @Test
    fun `another account's cursor is rejected`() {
        val store = mockk<SyncStore>()
        val cursor = codec.encode(UUID.randomUUID(), 1L)
        assertThrows(ForbiddenException::class.java) { service(store).pull(owner, cursor) }
    }

    private fun change(sequence: Long) = SyncChange(
        sequence, SyncResourceType.DOCUMENT, UUID.randomUUID(), 1L,
        SyncChangeType.CREATED, owner, Instant.EPOCH, false, mapOf("title" to "Doc"),
    )
}
