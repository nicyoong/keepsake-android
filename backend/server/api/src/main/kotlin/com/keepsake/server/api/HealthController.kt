package com.keepsake.server.api

import javax.sql.DataSource
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * Public health endpoints. Liveness proves the process runs. Readiness checks the
 * database that is required to serve traffic and returns no infrastructure details.
 */
@RestController
@RequestMapping("/api/v1")
class HealthController(private val dataSource: DataSource) {

    @GetMapping("/health")
    fun health() = ok()

    @GetMapping("/health/live")
    fun live() = ok()

    @GetMapping("/health/ready")
    fun ready(): ResponseEntity<HealthResponse> {
        val databaseReady = runCatching {
            dataSource.connection.use { connection ->
                connection.createStatement().use { statement ->
                    statement.queryTimeout = 2
                    statement.executeQuery("SELECT 1").use { rows -> rows.next() }
                }
            }
        }.getOrDefault(false)
        return if (databaseReady) {
            ResponseEntity.ok(ok())
        } else {
            ResponseEntity.status(503).body(HealthResponse("unavailable", SERVICE, VERSION))
        }
    }

    private fun ok() = HealthResponse("ok", SERVICE, VERSION)

    private companion object {
        const val SERVICE = "keepsake-server"
        const val VERSION = "0.1.0"
    }
}

data class HealthResponse(
    val status: String,
    val service: String,
    val version: String,
)
