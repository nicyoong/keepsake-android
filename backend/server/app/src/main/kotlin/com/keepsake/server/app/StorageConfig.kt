package com.keepsake.server.app

import com.keepsake.server.domain.documents.DocumentRepository
import com.keepsake.server.domain.storage.BinaryVersionPublished
import com.keepsake.server.domain.storage.DownloadService
import com.keepsake.server.domain.storage.FileSystemStorageProvider
import com.keepsake.server.domain.storage.StorageEncryption
import com.keepsake.server.domain.storage.StorageMaintenance
import com.keepsake.server.domain.storage.StoragePolicy
import com.keepsake.server.domain.storage.StorageProvider
import com.keepsake.server.domain.storage.StorageRepository
import com.keepsake.server.domain.storage.StorageTransactions
import com.keepsake.server.domain.security.AuditTrail
import com.keepsake.server.domain.storage.ClamAvTcpScanner
import com.keepsake.server.domain.storage.DocumentScanner
import com.keepsake.server.domain.storage.NoopDocumentScanner
import com.keepsake.server.domain.storage.UploadService
import com.keepsake.server.domain.sync.SyncChangeType
import com.keepsake.server.domain.sync.SyncResourceType
import com.keepsake.server.domain.sync.SyncStore
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.nio.file.Path
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.annotation.EnableScheduling

/**
 * Composition of the storage subsystem. The filesystem provider is the local and test
 * provider; an S3 compatible provider can replace it without a change in domain code.
 */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
class StorageConfig {

    @Bean
    fun storagePolicy(
        @Value("\${keepsake.storage.part-size:5242880}") partSize: Long,
        @Value("\${keepsake.storage.max-file-size:209715200}") maxFileSize: Long,
        @Value("\${keepsake.storage.max-quota-bytes:2147483648}") maxQuotaBytes: Long,
        @Value("\${keepsake.storage.upload-session-ttl-hours:24}") sessionTtlHours: Long,
        @Value("\${keepsake.storage.download-session-ttl-seconds:300}") downloadTtlSeconds: Long,
    ): StoragePolicy = StoragePolicy(
        partSize = partSize,
        maxFileSize = maxFileSize,
        maxQuotaBytes = maxQuotaBytes,
        uploadSessionTtl = Duration.ofHours(sessionTtlHours),
        downloadSessionTtl = Duration.ofSeconds(downloadTtlSeconds),
    )

    @Bean
    fun storageEncryption(
        @Value("\${keepsake.storage.encryption-key}") key: String,
        @Value("\${keepsake.storage.encryption-key-id:1}") keyId: Int,
        @Value("\${keepsake.storage.previous-encryption-keys:}") previous: String,
    ): StorageEncryption = StorageKeyRing.parse(keyId, key, previous)

    @Bean
    fun storageProvider(
        @Value("\${keepsake.storage.root:build/keepsake-storage}") root: String,
    ): StorageProvider = FileSystemStorageProvider(Path.of(root))

    @Bean
    fun documentScanner(
        @Value("\${keepsake.storage.scanner.host:}") host: String,
        @Value("\${keepsake.storage.scanner.port:0}") port: Int,
        @Value("\${keepsake.storage.scanner.required:false}") required: Boolean,
    ): DocumentScanner = if (host.isNotBlank() && port > 0) ClamAvTcpScanner(host, port) else {
        require(!required) { "keepsake.storage.scanner.host and port are required" }
        NoopDocumentScanner
    }

    @Bean
    fun uploadService(
        documents: DocumentRepository,
        repository: StorageRepository,
        transactions: StorageTransactions,
        storage: StorageProvider,
        encryption: StorageEncryption,
        policy: StoragePolicy,
        publisher: BinaryVersionPublished,
        clock: Clock,
        audit: AuditTrail,
        scanner: DocumentScanner,
    ): UploadService = UploadService(
        documents, repository, transactions, storage, encryption, policy, publisher,
        { Instant.now(clock) }, audit, scanner,
    )

    @Bean
    fun downloadService(
        repository: StorageRepository,
        storage: StorageProvider,
        encryption: StorageEncryption,
        policy: StoragePolicy,
        clock: Clock,
        audit: AuditTrail,
    ): DownloadService = DownloadService(repository, storage, encryption, policy, { Instant.now(clock) }, audit)

    @Bean
    fun storageMaintenance(
        repository: StorageRepository,
        storage: StorageProvider,
        uploads: UploadService,
        policy: StoragePolicy,
        clock: Clock,
    ): StorageMaintenance = StorageMaintenance(repository, storage, uploads, policy) { Instant.now(clock) }

    /**
     * Binary state is metadata, so it travels through the change feed. The document
     * version is unchanged; availability is an additional advisory field.
     */
    @Bean
    fun binaryVersionPublished(sync: SyncStore): BinaryVersionPublished = BinaryVersionPublished { version ->
        val current = sync.find(version.ownerId, SyncResourceType.DOCUMENT, version.documentId)
        if (current != null) {
            val payload = current.payload + mapOf(
                "binaryState" to version.state.name,
                "binaryVersion" to version.versionNumber.toString(),
                "binarySha256" to version.sha256,
                "binarySize" to version.fileSize.toString(),
                "binaryMimeType" to version.mimeType,
                "binaryEncryption" to version.encryptionAlgorithm,
            )
            sync.appendChange(
                version.ownerId, current.copy(payload = payload), SyncChangeType.UPDATED, version.createdAt,
            )
        }
    }
}
