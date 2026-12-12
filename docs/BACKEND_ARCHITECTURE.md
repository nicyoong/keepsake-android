# Keepsake backend architecture as built

This document describes the server foundation of Prompt 13. It is a modular monolith:
one deployable jar, explicit internal modules and no microservices. The Android app
remains the source of truth for every local workflow. The server stores account and
record metadata for a future synchronization milestone.

## 1. Modules

| Module | Responsibility | Depends on |
|---|---|---|
| `:server:common` | error model, pagination, no framework | none |
| `:server:domain` | account, document, entity, event and relationship rules and repository interfaces | common |
| `:server:persistence` | JPA entities, Spring Data repositories, adapters, Flyway migration | domain |
| `:server:security` | JWT issuing and validation, Argon2, refresh tokens, filters, Spring Security | domain |
| `:server:api` | REST controllers, DTOs, error mapping, OpenAPI | domain, security |
| `:server:app` | composition root, configuration, startup | api, persistence, security, domain, common |
| `:server:ingest` | reserved for a later ingestion milestone | domain |
| `:server:sync` | reserved for a later sync milestone | domain |

No module depends on `api` or `app`. Domain services have no Spring annotations; the
composition root in `ServiceConfig` wires them. This keeps the business rules testable
without a container.

## 2. Package by feature

Each feature has the same shape inside its module:

    api/auth, api/account, api/documents, api/entities, api/events, api/relationships
    domain/account, domain/documents, domain/entities, domain/events, domain/relationships
    persistence/account, persistence/documents, persistence/entities, persistence/events,
    persistence/relationships

A controller calls one domain service. A service authorizes with the account id from
the token, applies the rules and calls one repository interface. A persistence adapter
maps the domain record to one JPA entity. Controllers never see JPA entities and JPA
entities never leave the persistence module.

## 3. Request flow

1. `CorrelationIdFilter` copies or creates `X-Request-Id`, puts it in the MDC and the
   response header.
2. `AuthRateLimitFilter` limits register, login and refresh per client.
3. The Spring Security resource server validates the bearer JWT.
4. The controller validates the DTO with Jakarta Validation, takes the account id from
