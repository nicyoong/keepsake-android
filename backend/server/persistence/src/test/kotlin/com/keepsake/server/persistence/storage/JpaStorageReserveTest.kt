package com.keepsake.server.persistence.storage

import com.keepsake.server.common.ConflictException
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import java.time.Instant
import java.util.Optional
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class JpaStorageReserveTest {
    private val quotas = mockk<StorageQuotaJpaRepository>(relaxed = true)
    private val reservations = mockk<StorageReservationJpaRepository>(relaxed = true)
    private val repository = JpaStorageRepository(
        mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true),
        mockk(relaxed = true), mockk(relaxed = true), quotas, reservations,
    )
    private val owner = UUID.randomUUID()
    private val sessionId = UUID.randomUUID()
    private val now = Instant.parse("2026-01-01T10:00:00Z")

    private fun quota(max: Long = 100, used: Long = 0, reserved: Long = 0) =
        StorageQuotaJpaEntity(ownerId = owner, maxBytes = max, usedBytes = used, reservedBytes = reserved)

    @Test
    fun `reserve holds bytes and creates a reservation`() {
        val quota = quota()
        every { quotas.lockByOwnerId(owner) } returns quota
        every { reservations.findById(sessionId) } returns Optional.empty()
        every { quotas.save(any()) } answers { firstArg() }
        val captured = slot<StorageReservationJpaEntity>()
        every { reservations.save(capture(captured)) } answers { firstArg() }

        repository.reserve(owner, sessionId, 40, 100, now)

        assertEquals(40L, quota.reservedBytes)
        assertEquals("RESERVED", captured.captured.state)
        assertEquals(40L, captured.captured.bytes)
    }

    @Test
    fun `reserve rejects a request above the free quota`() {
        every { quotas.lockByOwnerId(owner) } returns quota(used = 80, reserved = 10)
        every { reservations.findById(sessionId) } returns Optional.empty()

        assertThrows(ConflictException::class.java) {
            repository.reserve(owner, sessionId, 20, 100, now)
        }
    }

    @Test
    fun `reserve is idempotent for an existing reservation`() {
        every { quotas.lockByOwnerId(owner) } returns quota()
        every { reservations.findById(sessionId) } returns Optional.of(
            StorageReservationJpaEntity(sessionId, owner, 10, "RESERVED", now, now),
        )

        repository.reserve(owner, sessionId, 10, 100, now)

        verify(exactly = 0) { reservations.save(any()) }
    }
}
