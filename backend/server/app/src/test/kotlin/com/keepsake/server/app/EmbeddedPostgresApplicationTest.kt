package com.keepsake.server.app

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import java.security.MessageDigest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.client.TestRestTemplate
import org.springframework.http.HttpEntity
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource

/**
 * Boots the real application on an embedded PostgreSQL server. Flyway runs the real
 * migration and Hibernate validates the mappings, so this test needs no Docker.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@SpringBootTest(
    classes = [KeepsakeServerApplication::class],
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
)
class EmbeddedPostgresApplicationTest {

    companion object {
        private val postgres: EmbeddedPostgres = EmbeddedPostgres.builder().start()
        private val storageRoot: java.nio.file.Path =
            java.nio.file.Files.createTempDirectory("keepsake-storage-test")
        private val mailRoot: java.nio.file.Path =
            java.nio.file.Files.createTempDirectory("keepsake-mail-test")

        @JvmStatic
        @DynamicPropertySource
        fun properties(registry: DynamicPropertyRegistry) {
            registry.add("spring.datasource.url") { postgres.getJdbcUrl("postgres", "postgres") }
            registry.add("spring.datasource.username") { "postgres" }
            registry.add("spring.datasource.password") { "postgres" }
            registry.add("spring.datasource.driver-class-name") { "org.postgresql.Driver" }
            registry.add("keepsake.storage.root") { storageRoot.toString() }
            registry.add("keepsake.security.password-reset-outbox") { mailRoot.toString() }
            registry.add("keepsake.storage.part-size") { "8" }
            registry.add("keepsake.security.max-auth-attempts-per-minute") { "1000" }
        }
    }

    @Autowired
    lateinit var rest: TestRestTemplate

    @Autowired
    lateinit var objectMapper: ObjectMapper

    @Autowired
    lateinit var sessions: com.keepsake.server.domain.account.AuthSessionRepository

    @Autowired
    lateinit var refreshTokens: com.keepsake.server.domain.account.RefreshTokenRepository

    @Autowired
    lateinit var audit: com.keepsake.server.domain.security.SecurityAuditRepository

    @Autowired
    lateinit var jdbc: org.springframework.jdbc.core.JdbcTemplate

    @Autowired
    lateinit var auditRetention: AuditRetentionJob

    @AfterAll
    fun stop() {
        postgres.close()
    }

    private fun json(value: String): JsonNode = objectMapper.readTree(value)

    private fun post(path: String, body: String, token: String? = null): org.springframework.http.ResponseEntity<String> {
        val headers = HttpHeaders()
        headers.contentType = MediaType.APPLICATION_JSON
        if (token != null) headers.setBearerAuth(token)
        return rest.exchange(path, HttpMethod.POST, HttpEntity(body, headers), String::class.java)
    }

    private fun get(path: String, token: String? = null): org.springframework.http.ResponseEntity<String> {
        val headers = HttpHeaders()
        if (token != null) headers.setBearerAuth(token)
        return rest.exchange(path, HttpMethod.GET, HttpEntity<Void>(headers), String::class.java)
    }

    private fun delete(path: String, token: String): org.springframework.http.ResponseEntity<String> {
        val headers = HttpHeaders()
        headers.setBearerAuth(token)
        return rest.exchange(path, HttpMethod.DELETE, HttpEntity<Void>(headers), String::class.java)
    }

    private fun register(email: String): JsonNode {
        val response = post(
            "/api/v1/auth/register",
            """{"email":"$email","password":"correct horse 42","displayName":"Test"}""",
        )
        assertEquals(HttpStatus.CREATED, response.statusCode)
        return json(response.body!!)
    }

    @Test
    fun healthIsPublicAndDatabaseIsReachable() {
        val response = get("/api/v1/health")
        assertEquals(HttpStatus.OK, response.statusCode)
        assertEquals("ok", json(response.body!!)["status"].asText())
    }

    @Test
    fun authSessionsAreStoredAndRevokedOnlyForTheirAccount() {
        val now = java.time.Instant.now().truncatedTo(java.time.temporal.ChronoUnit.SECONDS)
        val first = java.util.UUID.fromString(register("session-one@example.com")["user"]["id"].asText())
        val second = java.util.UUID.fromString(register("session-two@example.com")["user"]["id"].asText())
        val session = sessions.save(com.keepsake.server.domain.account.AuthSession(java.util.UUID.randomUUID(), first, "device-1", "Pixel", "1.0", now, now, now.plusSeconds(3600)))
        sessions.touch(session.id, now.plusSeconds(10))
        assertEquals(now.plusSeconds(10), sessions.findById(session.id)?.lastUsedAt)
        val token = refreshTokens.save(com.keepsake.server.domain.account.RefreshToken(java.util.UUID.randomUUID(), first, "hash-one", now.plusSeconds(3600), now, sessionId = session.id))
        assertEquals(session.id, refreshTokens.findByHash("hash-one")?.sessionId)
        assertEquals(token.id, refreshTokens.findByHash("hash-one")?.id)
        sessions.revokeAllForUser(first, now.plusSeconds(20))
        assertTrue(!sessions.findById(session.id)!!.isActive(now.plusSeconds(30)) && sessions.findAllByUserId(second).none { it.id == session.id })
    }

    @Test
    fun securityAuditEventsAreAppendOnlyAndQueryableByAccount() {
        val account = java.util.UUID.randomUUID()
        val event = com.keepsake.server.domain.security.SecurityAuditEvent(accountId = account, actorId = account, action = "TEST_ACTION", resourceType = "ACCOUNT")
        audit.append(event)
        assertEquals(event.id, audit.findByAccount(account).single().id)
        org.junit.jupiter.api.Assertions.assertThrows(org.springframework.dao.DataAccessException::class.java) {
            jdbc.update("UPDATE security_audit_events SET action = 'CHANGED' WHERE id = ?", event.id)
        }
        org.junit.jupiter.api.Assertions.assertThrows(org.springframework.dao.DataAccessException::class.java) {
            jdbc.update("DELETE FROM security_audit_events WHERE id = ?", event.id)
        }
    }

    @Test
    fun auditRetentionPurgesOnlyExpiredRows() {
        val account = java.util.UUID.randomUUID()
        val old = com.keepsake.server.domain.security.SecurityAuditEvent(
            accountId = account, action = "OLD_EVENT", resourceType = "TEST",
            occurredAt = java.time.Instant.now().minus(java.time.Duration.ofDays(400)),
        )
        val fresh = com.keepsake.server.domain.security.SecurityAuditEvent(accountId = account, action = "FRESH_EVENT", resourceType = "TEST")
        audit.append(old)
        audit.append(fresh)
        auditRetention.purgeExpired()
        val left = audit.findByAccount(account).map { it.action }
        assertTrue("OLD_EVENT" !in left && "FRESH_EVENT" in left)
        audit.append(old)
        org.junit.jupiter.api.Assertions.assertThrows(org.springframework.dao.DataAccessException::class.java) {
            jdbc.update("DELETE FROM security_audit_events WHERE id = ?", old.id)
        }
        org.junit.jupiter.api.Assertions.assertThrows(org.springframework.dao.DataAccessException::class.java) {
            jdbc.queryForObject("SELECT purge_security_audit_events(now())", Long::class.java)
        }
    }

    @Test
    fun rowLevelSecurityLimitsRowsToTheSessionAccount() {
        val owner = java.util.UUID.fromString(register("rls-owner@example.com")["user"]["id"].asText())
        val other = java.util.UUID.fromString(register("rls-other@example.com")["user"]["id"].asText())
        val first = java.util.UUID.randomUUID()
        val second = java.util.UUID.randomUUID()
        val now = java.sql.Timestamp.from(java.time.Instant.now())
        val insert = "INSERT INTO documents (id, owner_id, title, original_filename, mime_type, document_type, processing_status, created_at, updated_at) VALUES (?, ?, 'Test', 'test.pdf', 'application/pdf', 'PDF', 'READY', ?, ?)"
        jdbc.update(insert, first, owner, now, now)
        jdbc.update(insert, second, other, now, now)
        jdbc.execute("DROP ROLE IF EXISTS rls_probe")
        jdbc.execute("CREATE ROLE rls_probe NOLOGIN NOSUPERUSER")
        jdbc.execute("GRANT SELECT, INSERT ON documents TO rls_probe")
        val dataSource = jdbc.dataSource!!
        dataSource.connection.use { connection ->
            try {
                connection.createStatement().use { statement ->
                    statement.execute("SET ROLE rls_probe")
                    statement.execute("SELECT set_config('keepsake.account_id', '$owner', false)")
                    statement.executeQuery("SELECT id FROM documents WHERE id IN ('$first', '$second')").use { rows ->
                        val visible = mutableListOf<java.util.UUID>()
                        while (rows.next()) visible.add(rows.getObject(1, java.util.UUID::class.java))
                        assertEquals(listOf(first), visible)
                    }
                }
                org.junit.jupiter.api.Assertions.assertThrows(java.sql.SQLException::class.java) {
                    connection.prepareStatement(insert).use { statement ->
                        statement.setObject(1, java.util.UUID.randomUUID())
                        statement.setObject(2, other)
                        statement.setTimestamp(3, now)
                        statement.setTimestamp(4, now)
                        statement.executeUpdate()
                    }
                }
            } finally {
                connection.createStatement().use { statement ->
                    statement.execute("RESET ROLE")
                    statement.execute("RESET keepsake.account_id")
                }
            }
        }
    }

    @Test
    fun responsesCarryTheSecurityHeaders() {
        val response = get("/api/v1/health")
        assertEquals(HttpStatus.OK, response.statusCode)
        assertEquals("nosniff", response.headers.getFirst("X-Content-Type-Options"))
        assertEquals("DENY", response.headers.getFirst("X-Frame-Options"))
        assertEquals("no-referrer", response.headers.getFirst("Referrer-Policy"))
        assertTrue(response.headers.getFirst("Content-Security-Policy")!!.contains("default-src 'none'"))
        assertTrue(response.headers.getFirst("Permissions-Policy")!!.contains("camera=()"))
    }

    @Test
    fun openApiDocumentListsTheImplementedEndpoints() {
        assertEquals(HttpStatus.UNAUTHORIZED, get("/v3/api-docs").statusCode)
        val token = register("openapi@example.com")["accessToken"].asText()
        val response = get("/v3/api-docs", token)
        assertEquals(HttpStatus.OK, response.statusCode)
        val document = response.body!!
        assertTrue(document.contains("/api/v1/documents"))
        assertTrue(document.contains("bearerAuth"))
        assertTrue(document.contains("/api/v1/relationships"))
    }

    @Test
    fun twoAccountsRegisterAndCannotReadEachOthersDocuments() {
        val first = register("first@example.com")
        val second = register("second@example.com")
        val firstToken = first["accessToken"].asText()
        val secondToken = second["accessToken"].asText()

        val created = post(
            "/api/v1/documents",
            """{"title":"First lease","originalFilename":"lease.pdf","mimeType":"application/pdf","documentType":"PDF"}""",
            firstToken,
        )
        assertEquals(HttpStatus.CREATED, created.statusCode)
        val documentId = json(created.body!!)["id"].asText()

        assertEquals(HttpStatus.OK, get("/api/v1/documents/$documentId", firstToken).statusCode)
        assertEquals(HttpStatus.NOT_FOUND, get("/api/v1/documents/$documentId", secondToken).statusCode)
        assertEquals(HttpStatus.UNAUTHORIZED, get("/api/v1/documents").statusCode)
    }

    @Test
    fun loginRefreshAndLogoutRotateTheRefreshToken() {
        register("refresh@example.com")
        val login = post(
            "/api/v1/auth/login",
            """{"email":"refresh@example.com","password":"correct horse 42"}""",
        )
        assertEquals(HttpStatus.OK, login.statusCode)
        val refresh = json(login.body!!)["refreshToken"].asText()
        val rotated = post("/api/v1/auth/refresh", """{"refreshToken":"$refresh"}""")
        assertEquals(HttpStatus.OK, rotated.statusCode)
        val newRefresh = json(rotated.body!!)["refreshToken"].asText()
        val access = json(rotated.body!!)["accessToken"].asText()
        assertTrue(newRefresh != refresh)
        assertEquals(HttpStatus.UNAUTHORIZED, post("/api/v1/auth/refresh", """{"refreshToken":"$refresh"}""").statusCode)
        assertEquals(HttpStatus.UNAUTHORIZED, get("/api/v1/account", access).statusCode)
        assertEquals(HttpStatus.NO_CONTENT, post("/api/v1/auth/logout", """{"refreshToken":"$newRefresh"}""").statusCode)
    }

    @Test
    fun accountDeletionRemovesOwnedDataAndBlocksTheOldSession() {
        val first = register("delete-me@example.com")
        val token = first["accessToken"].asText()
        val created = post("/api/v1/documents", """{"title":"Delete lease","originalFilename":"lease.pdf","mimeType":"application/pdf","documentType":"PDF"}""", token)
        val documentId = java.util.UUID.fromString(json(created.body!!)["id"].asText())
        assertEquals(HttpStatus.NO_CONTENT, delete("/api/v1/account", token).statusCode)
        assertEquals(HttpStatus.UNAUTHORIZED, get("/api/v1/account", token).statusCode)
        assertEquals(HttpStatus.UNAUTHORIZED, post("/api/v1/auth/login", """{"email":"delete-me@example.com","password":"correct horse 42"}""").statusCode)
        assertEquals(0L, jdbc.queryForObject("SELECT count(*) FROM documents WHERE id = ?", java.lang.Long::class.java, documentId))
        val userId = java.util.UUID.fromString(first["user"]["id"].asText())
        assertTrue(audit.findByAccount(userId).any { it.action == "ACCOUNT_DELETED" } && audit.findByAccount(userId).any { it.action == "AUTH_REGISTERED" })
    }

    @Test
    fun aUserCanExportOwnDataWithoutSecretsAndItIsAudited() {
        val first = register("export-one@example.com")
        val second = register("export-two@example.com")
        val token = first["accessToken"].asText()
        assertEquals(HttpStatus.CREATED, post("/api/v1/documents", """{"title":"Export lease","originalFilename":"lease.pdf","mimeType":"application/pdf","documentType":"PDF"}""", token).statusCode)
        val response = get("/api/v1/account/export", token)
        assertEquals(HttpStatus.OK, response.statusCode)
        assertEquals("no-store", response.headers.cacheControl)
        val body = json(response.body!!)
        assertEquals("keepsake-export-v1", body["format"].asText())
        assertTrue(body["documents"].any { it["title"].asText() == "Export lease" })
        assertTrue(!response.body!!.contains("passwordHash") && !response.body!!.contains("refreshToken"))
        assertEquals(0, json(get("/api/v1/account/export", second["accessToken"].asText()).body!!)["documents"].size())
        assertTrue(audit.findByAccount(java.util.UUID.fromString(first["user"]["id"].asText())).any { it.action == "DATA_EXPORTED" })
    }

    @Test
    fun databaseRateLimiterSharesCountersAcrossInstances() {
        val clock = java.time.Clock.fixed(java.time.Instant.now(), java.time.ZoneOffset.UTC)
        val first = com.keepsake.server.security.JdbcRateLimiter(jdbc, 2, java.time.Duration.ofMinutes(1), clock)
        val second = com.keepsake.server.security.JdbcRateLimiter(jdbc, 2, java.time.Duration.ofMinutes(1), clock)
        assertTrue(first.tryAcquire("rate-test"))
        assertTrue(second.tryAcquire("rate-test"))
        assertTrue(!first.tryAcquire("rate-test"))
        assertTrue(second.tryAcquire("other-rate-test"))
    }

    @Test
    fun aUserCanExportOwnAuditEventsAndItIsAudited() {
        val first = register("audit-one@example.com")
        val second = register("audit-two@example.com")
        val token = first["accessToken"].asText()
        val userId = java.util.UUID.fromString(first["user"]["id"].asText())
        val response = get("/api/v1/account/audit", token)
        assertEquals(HttpStatus.OK, response.statusCode)
        assertEquals("no-store", response.headers.cacheControl)
        val body = json(response.body!!)
        assertEquals("keepsake-audit-v1", body["format"].asText())
        assertTrue(body["events"].any { it["action"].asText() == "AUTH_REGISTERED" })
        val other = json(get("/api/v1/account/audit", second["accessToken"].asText()).body!!)
        assertTrue(other["events"].none { it["accountId"].asText() == userId.toString() })
        assertTrue(audit.findByAccount(userId).any { it.action == "AUDIT_EXPORTED" })
    }

    @Test
    fun passwordResetChangesThePasswordAndRevokesTheOldSession() {
        val account = register("reset-user@example.com")
        val oldToken = account["accessToken"].asText()
        val requested = post("/api/v1/auth/password-reset/request", """{"email":"reset-user@example.com"}""")
        assertEquals(HttpStatus.ACCEPTED, requested.statusCode)
        val message = java.nio.file.Files.list(mailRoot).use { paths -> java.nio.file.Files.readString(paths.findFirst().orElseThrow()) }
        val resetToken = message.lines().first { it.startsWith("token=") }.removePrefix("token=")
        val confirmed = post("/api/v1/auth/password-reset/confirm", """{"token":"$resetToken","newPassword":"new password 123"}""")
        assertEquals(HttpStatus.NO_CONTENT, confirmed.statusCode)
        assertEquals(HttpStatus.UNAUTHORIZED, get("/api/v1/account", oldToken).statusCode)
        val old = post("/api/v1/auth/login", """{"email":"reset-user@example.com","password":"correct horse 42"}""")
        assertEquals(HttpStatus.UNAUTHORIZED, old.statusCode)
        val fresh = post("/api/v1/auth/login", """{"email":"reset-user@example.com","password":"new password 123"}""")
        assertEquals(HttpStatus.OK, fresh.statusCode)
        val reused = post("/api/v1/auth/login", """{"email":"reset-user@example.com","password":"new password 123"}""")
        assertEquals(HttpStatus.OK, reused.statusCode)
    }

    @Test
    fun aUserCanListAndRevokeOwnSessions() {
        val first = register("sessions@example.com")
        val second = register("other-sessions@example.com")
        val token = first["accessToken"].asText()
        val listed = json(get("/api/v1/auth/sessions", token).body!!)
        assertEquals(1, listed.size())
        assertEquals(true, listed[0]["current"].asBoolean())
        val sessionId = listed[0]["id"].asText()
        assertEquals(HttpStatus.NOT_FOUND, delete("/api/v1/auth/sessions/$sessionId", second["accessToken"].asText()).statusCode)
        assertEquals(HttpStatus.NO_CONTENT, delete("/api/v1/auth/sessions/$sessionId", token).statusCode)
        assertEquals(HttpStatus.UNAUTHORIZED, get("/api/v1/account", token).statusCode)
    }

    @Test
    fun syncPushIsIdempotentAndPullReturnsTheChange() {
        val account = register("sync@example.com")
        val token = account["accessToken"].asText()
        val device = java.util.UUID.randomUUID()
        val document = java.util.UUID.randomUUID()
        val registered = post(
            "/api/v1/devices",
            """{"deviceId":"$device","name":"Pixel","platform":"android","appVersion":"1.0"}""",
            token,
        )
        assertEquals(HttpStatus.CREATED, registered.statusCode)

        val push = """{"deviceId":"$device","protocolVersion":1,"operations":[{"operationId":"op-1",
            "resourceType":"DOCUMENT","resourceId":"$document","operationType":"UPSERT",
            "baseVersion":0,"payloadVersion":1,"payload":{"title":"Lease","originalFilename":"lease.pdf",
            "mimeType":"application/pdf","documentType":"PDF"}}]}"""
        val first = post("/api/v1/sync/push", push, token)
        assertEquals(HttpStatus.OK, first.statusCode)
        assertEquals("ACCEPTED", json(first.body!!)["outcomes"][0]["status"].asText())
        assertEquals(1, json(first.body!!)["outcomes"][0]["resourceVersion"].asInt())

        val repeated = post("/api/v1/sync/push", push, token)
        assertEquals("ACCEPTED", json(repeated.body!!)["outcomes"][0]["status"].asText())

        val pull = get("/api/v1/sync/pull", token)
        assertEquals(HttpStatus.OK, pull.statusCode)
        val changes = json(pull.body!!)["changes"]
        assertTrue(changes.any { it["resourceId"].asText() == document.toString() })
        assertTrue(json(pull.body!!)["nextCursor"].asText().isNotEmpty())
    }

    @Test
    fun syncDetectsConflictAndPropagatesTombstone() {
        val token = register("sync-conflict@example.com")["accessToken"].asText()
        val device = java.util.UUID.randomUUID()
        val document = java.util.UUID.randomUUID()
        post(
            "/api/v1/devices",
            """{"deviceId":"$device","name":"Pixel","platform":"android","appVersion":"1.0"}""",
            token,
        )
        fun push(operation: String, base: Int, title: String, type: String = "UPSERT") = post(
            "/api/v1/sync/push",
            """{"deviceId":"$device","protocolVersion":1,"operations":[{"operationId":"$operation",
                "resourceType":"DOCUMENT","resourceId":"$document","operationType":"$type",
                "baseVersion":$base,"payloadVersion":1,"payload":{"title":"$title","originalFilename":"lease.pdf",
                "mimeType":"application/pdf","documentType":"PDF"}}]}""",
            token,
        )
        assertEquals("ACCEPTED", json(push("op-1", 0, "First").body!!)["outcomes"][0]["status"].asText())
        assertEquals("ACCEPTED", json(push("op-2", 1, "Second").body!!)["outcomes"][0]["status"].asText())
        val stale = json(push("op-3", 1, "Lost").body!!)["outcomes"][0]
        assertEquals("CONFLICT", stale["status"].asText())
        assertEquals(2, stale["resourceVersion"].asInt())
        assertEquals("Second", stale["conflict"]["serverPayload"]["title"].asText())
        assertEquals("Lost", stale["conflict"]["clientPayload"]["title"].asText())

        assertEquals("ACCEPTED", json(push("op-4", 2, "", "DELETE").body!!)["outcomes"][0]["status"].asText())
        val changes = json(get("/api/v1/sync/pull", token).body!!)["changes"]
        val tombstone = changes.first { it["resourceId"].asText() == document.toString() && it["deleted"].asBoolean() }
        assertEquals(3, tombstone["resourceVersion"].asInt())
    }

    @Test
    fun crossAccountRelationshipIsRejected() {
        val first = register("owner@example.com")
        val second = register("stranger@example.com")
        val firstToken = first["accessToken"].asText()
        val secondToken = second["accessToken"].asText()

        val document = post(
            "/api/v1/documents",
            """{"title":"Lease","originalFilename":"lease.pdf","mimeType":"application/pdf","documentType":"PDF"}""",
            firstToken,
        )
        val documentId = json(document.body!!)["id"].asText()
        val entity = post(
            "/api/v1/entities",
            """{"kind":"ORG","canonicalName":"Acme"}""",
            firstToken,
        )
        val entityId = json(entity.body!!)["id"].asText()

        val attempt = post(
            "/api/v1/relationships",
            """{"sourceType":"DOCUMENT","sourceId":"$documentId","targetType":"ENTITY","targetId":"$entityId","relationshipType":"REFERENCES"}""",
            secondToken,
        )
        assertEquals(HttpStatus.FORBIDDEN, attempt.statusCode)
        assertEquals("RELATIONSHIP_ENDPOINT_NOT_OWNED", json(attempt.body!!)["code"].asText())

        val created = post(
            "/api/v1/relationships",
            """{"sourceType":"DOCUMENT","sourceId":"$documentId","targetType":"ENTITY","targetId":"$entityId","relationshipType":"REFERENCES"}""",
            firstToken,
        )
        assertEquals(HttpStatus.CREATED, created.statusCode)
        assertNotNull(json(created.body!!)["id"].asText())
    }

    @Test
    fun aDocumentBinaryUploadsDownloadsAndReplacesItsVersion() {
        val token = register("storage@example.com")["accessToken"].asText()
        val documentId = createDocument(token)
        val first = pdf(4)
        val versionOne = upload(token, documentId, first)
        assertEquals(1, versionOne["versionNumber"].asInt())
        assertEquals(sha(first), versionOne["sha256"].asText())
        assertArrayEquals(first, download(token, documentId))

        val usageResponse = get("/api/v1/storage/usage", token)
        assertEquals(HttpStatus.OK, usageResponse.statusCode, usageResponse.body)
        val usage = json(usageResponse.body!!)
        assertEquals(first.size.toLong(), usage["usedBytes"].asLong())

        val second = pdf(9)
        val versionTwo = upload(token, documentId, second)
        assertEquals(2, versionTwo["versionNumber"].asInt())
        assertArrayEquals(second, download(token, documentId))
        val versions = json(get("/api/v1/documents/$documentId/versions", token).body!!)
        assertEquals(2, versions.size())
    }

    @Test
    fun anInterruptedUploadResumesAndAPartChecksumIsChecked() {
        val token = register("resume@example.com")["accessToken"].asText()
        val documentId = createDocument(token)
        val bytes = pdf(6)
        val session = startUpload(token, documentId, bytes)
        val uploadId = session["uploadId"].asText()
        val partSize = session["partSize"].asInt()
        val parts = session["expectedParts"].asInt()
        assertTrue(parts > 1)
        val firstSlice = bytes.copyOfRange(0, partSize)
        assertEquals(HttpStatus.OK, putPart(token, uploadId, 1, firstSlice, sha(firstSlice)).statusCode)
        val incomplete = postEmpty(token, "/api/v1/uploads/$uploadId/complete")
        assertEquals(HttpStatus.BAD_REQUEST, incomplete.statusCode)
        assertEquals("UPLOAD_INCOMPLETE", json(incomplete.body!!)["code"].asText())
        assertEquals(
            HttpStatus.BAD_REQUEST,
            putPart(token, uploadId, 2, firstSlice, "0".repeat(64)).statusCode,
        )
        for (number in 2..parts) {
            val start = (number - 1) * partSize
            val slice = bytes.copyOfRange(start, minOf(bytes.size, start + partSize))
            assertEquals(HttpStatus.OK, putPart(token, uploadId, number, slice, sha(slice)).statusCode)
        }
        assertEquals(HttpStatus.OK, postEmpty(token, "/api/v1/uploads/$uploadId/complete").statusCode)
    }

    @Test
    fun aBinaryCannotBeReadOrChangedByAnotherAccount() {
        val ownerToken = register("binary-owner@example.com")["accessToken"].asText()
        val strangerToken = register("binary-stranger@example.com")["accessToken"].asText()
        val documentId = createDocument(ownerToken)
        val bytes = pdf(3)
        val session = startUpload(ownerToken, documentId, bytes)
        assertEquals(
            HttpStatus.NOT_FOUND,
            get("/api/v1/uploads/${session["uploadId"].asText()}", strangerToken).statusCode,
        )
        assertEquals(
            HttpStatus.NOT_FOUND,
            post("/api/v1/documents/$documentId/downloads", "{}", strangerToken).statusCode,
        )
        upload(ownerToken, documentId, bytes)
        assertEquals(
            HttpStatus.NOT_FOUND,
            post("/api/v1/documents/$documentId/downloads", "{}", strangerToken).statusCode,
        )
    }

    @Test
    fun aDownloadSupportsOneByteRange() {
        val token = register("range@example.com")["accessToken"].asText()
        val documentId = createDocument(token)
        val bytes = pdf(3)
        upload(token, documentId, bytes)
        val created = post("/api/v1/documents/$documentId/downloads", "{}", token)
        val downloadId = json(created.body!!)["downloadId"].asText()
        val headers = HttpHeaders()
        headers.setBearerAuth(token)
        headers.set(HttpHeaders.RANGE, "bytes=1-3")
        val response = rest.exchange(
            "/api/v1/downloads/$downloadId", HttpMethod.GET, HttpEntity<Void>(headers), ByteArray::class.java,
        )
        assertEquals(HttpStatus.PARTIAL_CONTENT, response.statusCode)
        assertArrayEquals(bytes.copyOfRange(1, 4), response.body!!)
    }

    private fun createDocument(token: String): String {
        val created = post(
            "/api/v1/documents",
            """{"title":"Lease","originalFilename":"lease.pdf","mimeType":"application/pdf","documentType":"PDF"}""",
            token,
        )
        assertEquals(HttpStatus.CREATED, created.statusCode)
        return json(created.body!!)["id"].asText()
    }

    private fun pdf(lines: Int): ByteArray =
        ("%PDF-1.7\n" + "content line\n".repeat(lines)).toByteArray()

    private fun sha(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun startUpload(token: String, documentId: String, bytes: ByteArray): JsonNode {
        val created = post(
            "/api/v1/documents/$documentId/uploads",
            """{"expectedSize":${bytes.size},"sha256":"${sha(bytes)}","mimeType":"application/pdf","originalFilename":"lease.pdf"}""",
            token,
        )
        assertEquals(HttpStatus.CREATED, created.statusCode)
        return json(created.body!!)
    }

    private fun upload(token: String, documentId: String, bytes: ByteArray): JsonNode {
        val session = startUpload(token, documentId, bytes)
        val uploadId = session["uploadId"].asText()
        val partSize = session["partSize"].asInt()
        for (number in 1..session["expectedParts"].asInt()) {
            val start = (number - 1) * partSize
            val slice = bytes.copyOfRange(start, minOf(bytes.size, start + partSize))
            val response = putPart(token, uploadId, number, slice, sha(slice))
            assertEquals(HttpStatus.OK, response.statusCode, response.body)
        }
        val completed = postEmpty(token, "/api/v1/uploads/$uploadId/complete")
        assertEquals(HttpStatus.OK, completed.statusCode, completed.body)
        return json(completed.body!!)
    }

    private fun putPart(
        token: String,
        uploadId: String,
        number: Int,
        bytes: ByteArray,
        checksum: String,
    ): org.springframework.http.ResponseEntity<String> {
        val headers = HttpHeaders()
        headers.contentType = MediaType.APPLICATION_OCTET_STREAM
        headers.setBearerAuth(token)
        headers.set("X-Part-SHA256", checksum)
        return rest.exchange(
            "/api/v1/uploads/$uploadId/parts?partNumber=$number",
            HttpMethod.POST, HttpEntity(bytes, headers), String::class.java,
        )
    }

    private fun postEmpty(token: String, path: String): org.springframework.http.ResponseEntity<String> {
        val headers = HttpHeaders()
        headers.setBearerAuth(token)
        return rest.exchange(path, HttpMethod.POST, HttpEntity<Void>(headers), String::class.java)
    }

    private fun download(token: String, documentId: String): ByteArray {
        val created = post("/api/v1/documents/$documentId/downloads", "{}", token)
        assertEquals(HttpStatus.CREATED, created.statusCode)
        val downloadId = json(created.body!!)["downloadId"].asText()
        val headers = HttpHeaders()
        headers.setBearerAuth(token)
        val response = rest.exchange(
            "/api/v1/downloads/$downloadId", HttpMethod.GET, HttpEntity<Void>(headers), ByteArray::class.java,
        )
        assertEquals(HttpStatus.OK, response.statusCode)
        return response.body!!
    }
}
