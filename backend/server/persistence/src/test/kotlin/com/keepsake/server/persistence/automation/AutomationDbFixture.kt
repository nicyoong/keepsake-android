package com.keepsake.server.persistence.automation

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres
import java.sql.Timestamp
import java.time.Instant
import java.util.UUID
import org.flywaydb.core.Flyway
import org.springframework.jdbc.core.JdbcTemplate

object AutomationDbFixture {
    private val postgres = EmbeddedPostgres.builder().start()
    val jdbc: JdbcTemplate by lazy {
        val ds = postgres.getPostgresDatabase()
        Flyway.configure().dataSource(ds).locations("classpath:db/migration").load().migrate()
        JdbcTemplate(ds)
    }
    fun account(): UUID {        val id = UUID.randomUUID(); val ts = Timestamp.from(Instant.parse("2026-01-01T00:00:00Z"))
        jdbc.update("INSERT INTO users (id, email, normalized_email, password_hash, display_name, status, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
            id, "u$id@example.com", "u$id@example.com", "hash", "User", "ACTIVE", ts, ts)
        return id
    }
    fun document(account: UUID): UUID {        val id = UUID.randomUUID(); val ts = Timestamp.from(Instant.parse("2026-01-01T00:00:00Z"))
        jdbc.update("INSERT INTO documents (id, owner_id, title, original_filename, mime_type, document_type, processing_status, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
            id, account, "Lease", "lease.pdf", "application/pdf", "PDF", "READY", ts, ts)
        return id
    }
}
