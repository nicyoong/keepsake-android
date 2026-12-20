package com.keepsake.server.security

import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant
import java.util.UUID

/** Delivers a password reset token to the account email address. */
fun interface PasswordResetNotifier {
    fun send(email: String, token: String, expiresAt: Instant)
}

/**
 * Local development and test notifier. It writes the message to a private local
 * outbox file instead of sending email. Production must use a real mail adapter.
 */
class OutboxPasswordResetNotifier(private val directory: Path) : PasswordResetNotifier {
    init {
        require(directory.toString().isNotBlank()) { "Password reset outbox directory must be set" }
    }

    override fun send(email: String, token: String, expiresAt: Instant) {
        Files.createDirectories(directory)
        val file = directory.resolve("password-reset-${UUID.randomUUID()}.txt")
        Files.writeString(file, "to=$email\nexpiresAt=$expiresAt\ntoken=$token\n")
    }
}
