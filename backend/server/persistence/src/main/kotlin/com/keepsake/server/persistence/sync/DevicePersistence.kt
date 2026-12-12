package com.keepsake.server.persistence.sync

import com.keepsake.server.domain.sync.Device
import com.keepsake.server.domain.sync.DeviceRepository
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Component

@Entity
@Table(name = "devices")
class DeviceJpaEntity(
    @Id var id: UUID = UUID.randomUUID(),
    @Column(name = "account_id", nullable = false) var accountId: UUID = UUID.randomUUID(),
    @Column(nullable = false) var name: String = "",
    @Column(nullable = false) var platform: String = "",
    @Column(name = "app_version", nullable = false) var appVersion: String = "",
    @Column(name = "registered_at", nullable = false) var registeredAt: Instant = Instant.EPOCH,
    @Column(name = "last_sync_at") var lastSyncAt: Instant? = null,
    @Column(nullable = false) var active: Boolean = true,
)

interface DeviceJpaRepository : JpaRepository<DeviceJpaEntity, UUID> {
    fun findAllByAccountIdOrderByRegisteredAtAscIdAsc(accountId: UUID): List<DeviceJpaEntity>
    fun findFirstByAccountIdAndLastSyncAtNotNullOrderByLastSyncAtDesc(accountId: UUID): DeviceJpaEntity?
}

@Component
class JpaDeviceRepository(private val rows: DeviceJpaRepository) : DeviceRepository {

    override fun findById(id: UUID): Device? = rows.findById(id).orElse(null)?.toDomain()

    override fun findAll(accountId: UUID): List<Device> =
        rows.findAllByAccountIdOrderByRegisteredAtAscIdAsc(accountId).map { it.toDomain() }

    override fun save(device: Device): Device = rows.save(device.toEntity()).toDomain()
}

fun DeviceJpaRepository.lastSyncAt(accountId: UUID): Instant? =
    findFirstByAccountIdAndLastSyncAtNotNullOrderByLastSyncAtDesc(accountId)?.lastSyncAt

private fun DeviceJpaEntity.toDomain() = Device(id, accountId, name, platform, appVersion, registeredAt, lastSyncAt, active)

private fun Device.toEntity() = DeviceJpaEntity(id, accountId, name, platform, appVersion, registeredAt, lastSyncAt, active)
