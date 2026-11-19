package com.keepsake.server.app

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIf
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.client.TestRestTemplate
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.utility.DockerImageName

/**
 * Boots the full Spring context against a real PostgreSQL (via Testcontainers)
 * and verifies the health endpoint. This is the database connectivity test.
 *
 * The pgvector image is used so the Flyway migration that creates the vector
 * extension is exercised. These tests are skipped cleanly when Docker is
 * not available (disabledWithoutDocker plus an enabledIf guard).
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(
    classes = [KeepsakeServerApplication::class],
    webEnvironment = WebEnvironment.RANDOM_PORT,
    properties = ["spring.flyway.enabled=true"],
)
class ApplicationContextTest {

    companion object {
        @Container
        @JvmStatic
        val pgvector = PostgreSQLContainer(DockerImageName.parse("pgvector/pgvector:pg16"))
            .withDatabaseName("keepsake")
            .withUsername("keepsake")
            .withPassword("keepsake")

        @DynamicPropertySource
        @JvmStatic
        fun props(registry: DynamicPropertyRegistry) {
            registry.add("spring.datasource.url") { pgvector.jdbcUrl }
            registry.add("spring.datasource.username") { pgvector.username }
            registry.add("spring.datasource.password") { pgvector.password }
            registry.add("spring.datasource.driver-class-name") { "org.postgresql.Driver" }
        }

        @JvmStatic
        fun dockerAvailable(): Boolean {
            // Detect a docker CLI on PATH. Portable, no extra testcontainers dep.
            try {
                val pb = ProcessBuilder("docker", "version").redirectErrorStream(true)
                val p = pb.start()
                p.inputStream.readBytes()
                return p.waitFor() == 0
            } catch (_: Exception) {
                return false
            }
        }
    }

    @Autowired
    lateinit var rest: TestRestTemplate

    @Test
    @EnabledIf("dockerAvailable")
    fun contextLoads() {
        // If the context fails to load, this test fails.
    }

    @Test
    @EnabledIf("dockerAvailable")
    fun healthEndpointReturnsOk() {
        val body = rest.getForEntity(
            "/api/v1/health",
            com.keepsake.server.api.HealthResponse::class.java,
        ).body
        assertNotNull(body)
        assertEquals("ok", body!!.status)
        assertEquals("0.1.0", body.version)
    }
}
