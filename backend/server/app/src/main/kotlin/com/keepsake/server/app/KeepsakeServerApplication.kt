package com.keepsake.server.app

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.context.annotation.ComponentScan

@SpringBootApplication
@ComponentScan(
    basePackages = [
        "com.keepsake.server.api",
        "com.keepsake.server.security",
        "com.keepsake.server.persistence",
        "com.keepsake.server.sync",
        "com.keepsake.server.ingest",
        "com.keepsake.server.app",
    ]
)
class KeepsakeServerApplication

fun main(args: Array<String>) {
    runApplication<KeepsakeServerApplication>(*args)
}
