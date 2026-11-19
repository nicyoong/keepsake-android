package com.keepsake.core.common

import java.time.Instant
import java.util.Random

/**
 * ULID-style identifier: 10 chars of Crockford base32 time (48-bit ms) +
 * 16 chars of base32 randomness (80-bit).
 */
object Ulid {
    private const val CR = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
    private val random = Random()

    fun new(): String {
        val time = Instant.now().toEpochMilli()
        val sb = StringBuilder(26)
        var t = time
        repeat(10) {
            sb.append(CR[t.and(0x1F).toInt()])
            t = t ushr 5
        }
        repeat(16) {
            sb.append(CR[random.nextInt(32)])
        }
        return sb.toString()
    }

    fun now(): String = new()
}
