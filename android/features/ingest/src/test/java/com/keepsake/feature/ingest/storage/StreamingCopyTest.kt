package com.keepsake.feature.ingest.storage

import java.io.ByteArrayInputStream
import java.io.File
import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class StreamingCopyTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `the copy is hashed and reported while streaming`() {
        val bytes = "%PDF-1.7\nhello".toByteArray()
        val file = File(folder.root, "staged.part")
        val progress = mutableListOf<Long>()

        val result = StreamingCopy(file) { progress += it }.copyFrom { ByteArrayInputStream(bytes) }
        val sha = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

        assertEquals(sha, result.sha256)
        assertEquals(bytes.size.toLong(), result.sizeBytes)
        assertEquals(listOf(bytes.size.toLong()), progress)
        assertEquals(bytes.toList(), file.readBytes().toList())
    }
}
