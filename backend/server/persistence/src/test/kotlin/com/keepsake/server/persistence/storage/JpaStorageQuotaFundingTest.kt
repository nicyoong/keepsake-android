package com.keepsake.server.persistence.storage

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.time.Instant
import java.util.Optional
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class JpaStorageQuotaFundingTest {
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

    private fun reservation() =
        StorageReservationJpaEntity(sessionId, owner, 10, "RESERVED", now, now)

    private fun stub(reservation: StorageReservationJpaEntity? = reservation()) {
        every { reservations.findById(sessionId) } returns Optional.ofNullable(reservation)
        every { quotas.lockByOwnerId(owner) } returns quota(reserved = 30)
        every { quotas.save(any()) } answers { firstArg() }
        every { reservations.save(any()) } answers { firstArg() }
    }

    @Test
    fun `consume moves reserved bytes to used bytes once`() {
        val reservation = reservation()
        stub(reservation)
        val quota = quota(reserved = 30)
        every { quotas.lockByOwnerId(owner) } returns quota

        repository.consume(owner, sessionId, 10, now)

        assertEquals(20L, quota.reservedBytes)
        assertEquals(10L, quota.usedBytes)
        assertEquals("CONSUMED", reservation.state)
        repository.consume(owner, sessionId, 10, now)
        assertEquals(10L, quota.usedBytes)
    }

    @Test
    fun `consume and release ignore a missing reservation`() {
        stub(null)
        repository.consume(owner, sessionId, 10, now)
        repository.release(owner, sessionId, 10, now)
        verify(exactly = 0) { quotas.save(any()) }
    }

    @Test
    fun `release frees reserved bytes`() {
        val reservation = reservation()
        val quota = quota(reserved = 30)
        stub(reservation)
        every { quotas.lockByOwnerId(owner) } returns quota

        repository.release(owner, sessionId, 10, now)

        assertEquals(20L, quota.reservedBytes)
        assertEquals("RELEASED", reservation.state)
    }

    @Test
    fun `a missing quota row starts with the requested limit`() {
        every { quotas.lockByOwnerId(owner) } returns null
        every { quotas.save(any()) } answers { firstArg() }

        assertEquals(100L, repository.quota(owner, 100).maxBytes)
        every { quotas.save(any()) } answers {
            firstArg<StorageQuotaJpaEntity>().also { assertEquals(1L, it.maxBytes) }
        }
        repository.quota(owner, 0)
    }
}
