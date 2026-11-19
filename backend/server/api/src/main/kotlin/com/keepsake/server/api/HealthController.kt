package com.keepsake.server.api

import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * A simple health endpoint. This is the only endpoint in v1;
 * no business features are implemented yet.
 */
@RestController
@RequestMapping("/api/v1")
class HealthController {

    @GetMapping("/health")
    fun health() = HealthResponse(
        status = "ok",
        service = "keepsake-server",
        version = "0.1.0",
    )
}

data class HealthResponse(
    val status: String,
    val service: String,
    val version: String,
)
