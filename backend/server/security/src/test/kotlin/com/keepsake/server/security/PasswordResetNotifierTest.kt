package com.keepsake.server.security

import java.nio.file.Files
import java.time.Instant
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class PasswordResetNotifierTest {

    @TempDir
    lateinit var directory: Path

    @Test
    fun theLocalOutboxWritesTheResetMessage() {
        val expiresAt = Instant.parse("2026-01-01T10:30:00Z")
        OutboxPasswordResetNotifier(directory.resolve("outbox")).send("ada@example.com", "token-1", expiresAt)
        val files = Files.list(directory.resolve("outbox")).use { it.toList() }
        assertEquals(1, files.size)
        val text = Files.readString(files.single())
        assertTrue(text.contains("to=ada@example.com"))
        assertTrue(text.contains("token=token-1"))
        assertTrue(text.contains("2026-01-01T10:30:00Z"))
    }

    @Test
    fun aBlankOutboxDirectoryIsRejected() {
        assertThrows(IllegalArgumentException::class.java) { OutboxPasswordResetNotifier(Path.of(" ")) }
    }
}
