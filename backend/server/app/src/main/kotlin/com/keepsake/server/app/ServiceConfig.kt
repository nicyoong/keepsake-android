package com.keepsake.server.app

import com.keepsake.server.domain.account.AccountDeletionService
import com.keepsake.server.domain.account.AccountDeletionStore
import com.keepsake.server.domain.account.AccountExportService
import com.keepsake.server.domain.account.AccountService
import com.keepsake.server.domain.automation.AutomationRepository
import com.keepsake.server.domain.automation.AutomationService
import com.keepsake.server.domain.account.RefreshTokenRepository
import com.keepsake.server.domain.account.UserRepository
import com.keepsake.server.domain.documents.DocumentRepository
import com.keepsake.server.domain.documents.DocumentService
import com.keepsake.server.domain.entities.EntityRepository
import com.keepsake.server.domain.entities.EntityService
import com.keepsake.server.domain.events.EventRepository
import com.keepsake.server.domain.events.EventService
import com.keepsake.server.domain.relationships.RelationshipRepository
import com.keepsake.server.domain.relationships.RelationshipService
import com.keepsake.server.domain.sync.DeviceRepository
import com.keepsake.server.domain.sync.DeviceService
import com.keepsake.server.domain.sync.SyncCursorCodec
import com.keepsake.server.domain.sync.SyncService
import com.keepsake.server.domain.sync.SyncStore
import com.keepsake.server.domain.sync.SyncTransactions
import java.time.Clock
import java.time.Instant
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/**
 * The composition root. Domain services stay free of Spring annotations, so every
 * dependency is wired here and each service is a plain constructor call.
 */
@Configuration(proxyBeanMethods = false)
class ServiceConfig {

    @Bean
    fun automationService(repository: AutomationRepository, clock: Clock): AutomationService =
        AutomationService(repository, clock = { clock.millis() })

    @Bean
    fun accountService(users: UserRepository, refreshTokens: RefreshTokenRepository): AccountService =
        AccountService(users, refreshTokens)

    @Bean
    fun documentService(
        documents: DocumentRepository,
        audit: com.keepsake.server.domain.security.AuditTrail,
    ): DocumentService = DocumentService(documents, audit)

    @Bean
    fun accountDeletionService(
        users: UserRepository,
        store: AccountDeletionStore,
        storage: com.keepsake.server.domain.storage.StorageProvider,
        audit: com.keepsake.server.domain.security.AuditTrail,
    ): AccountDeletionService = AccountDeletionService(users, store, storage, audit)

    @Bean
    fun accountExportService(
        accounts: AccountService,
        documents: DocumentService,
        entities: EntityService,
        events: EventService,
        relationships: RelationshipService,
        audit: com.keepsake.server.domain.security.AuditTrail,
    ): AccountExportService = AccountExportService(accounts, documents, entities, events, relationships, audit)

    @Bean
    fun entityService(entities: EntityRepository): EntityService = EntityService(entities)

    @Bean
    fun eventService(events: EventRepository, documents: DocumentRepository): EventService =
        EventService(events, documents)

    @Bean
    fun relationshipService(
        relationships: RelationshipRepository,
        documents: DocumentRepository,
        entities: EntityRepository,
        events: EventRepository,
    ): RelationshipService = RelationshipService(relationships, documents, entities, events)

    @Bean
    fun deviceService(devices: DeviceRepository): DeviceService = DeviceService(devices)

    @Bean
    fun syncCursorCodec(
        @Value("\${keepsake.sync.cursor-secret:local-sync-cursor-secret-change-me}") secret: String,
        @Value("\${keepsake.sync.cursor-key-id:1}") keyId: String,
        @Value("\${keepsake.sync.previous-cursor-secrets:}") previous: String,
    ): SyncCursorCodec = SyncCursorCodec(keyId, secret, previous)

    @Bean
    fun syncService(
        store: SyncStore,
        devices: DeviceService,
        transactions: SyncTransactions,
        cursorCodec: SyncCursorCodec,
        clock: Clock,
    ): SyncService = SyncService(store, devices, transactions, cursorCodec) { Instant.now(clock) }
}
