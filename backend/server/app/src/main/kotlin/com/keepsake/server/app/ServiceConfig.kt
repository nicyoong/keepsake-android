package com.keepsake.server.app

import com.keepsake.server.domain.account.AccountService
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
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/**
 * The composition root. Domain services stay free of Spring annotations, so every
 * dependency is wired here and each service is a plain constructor call.
 */
@Configuration(proxyBeanMethods = false)
class ServiceConfig {

    @Bean
    fun accountService(users: UserRepository, refreshTokens: RefreshTokenRepository): AccountService =
        AccountService(users, refreshTokens)

    @Bean
    fun documentService(documents: DocumentRepository): DocumentService = DocumentService(documents)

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
}
