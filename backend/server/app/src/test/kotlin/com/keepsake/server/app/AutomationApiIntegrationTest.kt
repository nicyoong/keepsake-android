package com.keepsake.server.app

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.keepsake.server.domain.automation.AutomationService
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres
import java.nio.file.Files
import java.time.LocalDate
import java.util.UUID
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterAll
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

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@SpringBootTest(classes = [KeepsakeServerApplication::class], webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AutomationApiIntegrationTest {
    companion object {
        private val postgres: EmbeddedPostgres = EmbeddedPostgres.builder().start()
        private val storageRoot = Files.createTempDirectory("keepsake-automation-test")
        @JvmStatic @DynamicPropertySource
        fun properties(registry: DynamicPropertyRegistry) {
            registry.add("spring.datasource.url") { postgres.getJdbcUrl("postgres", "postgres") }
            registry.add("spring.datasource.username") { "postgres" }
            registry.add("spring.datasource.password") { "postgres" }
            registry.add("spring.datasource.driver-class-name") { "org.postgresql.Driver" }
            registry.add("keepsake.storage.root") { storageRoot.toString() }
        }
    }
    @Autowired lateinit var rest: TestRestTemplate
    @Autowired lateinit var mapper: ObjectMapper
    @Autowired lateinit var automation: AutomationService
    @AfterAll fun stop() = postgres.close()
    private fun json(value: String): JsonNode = mapper.readTree(value)
    private fun send(method: HttpMethod, path: String, body: String? = null, token: String? = null) =
        rest.exchange(path, method, HttpEntity(body, HttpHeaders().apply {
            contentType = MediaType.APPLICATION_JSON; if (token != null) setBearerAuth(token)
        }), String::class.java)
    private fun token(email: String): String = json(send(HttpMethod.POST, "/api/v1/auth/register",
        """{"email":"$email","password":"correct horse 42","displayName":"Test"}""").body!!)["accessToken"].asText()

    @Test
    fun `account rule processes confirmed field and manages reminders with isolation`() {
        val owner = token("automation-owner@example.com"); val other = token("automation-other@example.com")
        val doc = json(send(HttpMethod.POST, "/api/v1/documents",
            """{"title":"Policy","originalFilename":"policy.pdf","mimeType":"application/pdf","documentType":"PDF"}""", owner).body!!)["id"].asText()
        assertThat(send(HttpMethod.POST, "/api/v1/automation/rules", """{"template":"INSURANCE_EXPIRATION"}""", owner).statusCode).isEqualTo(HttpStatus.CREATED)
        val date = LocalDate.now().plusDays(45)
        val event = """{"id":"evt-${UUID.randomUUID()}","type":"EXTRACTED_FIELD_CONFIRMED","aggregateType":"document","aggregateId":"$doc","occurredAt":${System.currentTimeMillis()},"payload":{"fieldId":"f1","fieldName":"expiration_date","documentId":"$doc","date":"$date","category":"INSURANCE"}}"""
        val published = send(HttpMethod.POST, "/api/v1/automation/events", event, owner)
        assertThat(published.statusCode).isEqualTo(HttpStatus.ACCEPTED)
        assertThat(json(published.body!!)["accepted"].asBoolean()).isTrue()
        assertThat(automation.processPending()).isGreaterThanOrEqualTo(1)
        val reminders = json(send(HttpMethod.GET, "/api/v1/automation/reminders", token = owner).body!!)
        assertThat(reminders.size()).isEqualTo(3)
        val id = reminders[0]["id"].asText()
        assertThat(json(send(HttpMethod.POST, "/api/v1/automation/reminders/$id/complete", "{}", owner).body!!)["status"].asText()).isEqualTo("COMPLETED")
        assertThat(json(send(HttpMethod.GET, "/api/v1/automation/reminders", token = other).body!!).size()).isZero()
    }
}
