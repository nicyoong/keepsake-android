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
    ): StorageEncryption = StorageEncryption(key)

    @Bean
    fun storageProvider(
        @Value("\${keepsake.storage.root:build/keepsake-storage}") root: String,
    ): StorageProvider = FileSystemStorageProvider(Path.of(root))

    @Bean
    fun uploadService(
        documents: DocumentRepository,
        repository: StorageRepository,
        transactions: StorageTransactions,
        storage: StorageProvider,
        encryption: StorageEncryption,
