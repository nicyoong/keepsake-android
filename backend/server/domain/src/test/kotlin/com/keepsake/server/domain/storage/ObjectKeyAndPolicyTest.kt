package com.keepsake.server.domain.storage

import com.keepsake.server.common.BadRequestException
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ObjectKeyAndPolicyTest {

    private val owner = UUID.fromString("11111111-1111-1111-1111-111111111111")
    private val document = UUID.fromString("22222222-2222-2222-2222-222222222222")

    @Test
    fun keysAreAccountScopedAndUnguessable() {
        val first = ObjectKeyFactory.key(owner, document, 1)
        val second = ObjectKeyFactory.key(owner, document, 1)
        assertTrue(first.startsWith("documents/$owner/$document/v1-"))
        assertTrue(first != second)
        assertTrue(ObjectKeyFactory.validate(first) == first)
    }

    @Test
    fun traversalKeysAreRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            ObjectKeyFactory.validate("documents/../secret")
        }
        assertThrows(IllegalArgumentException::class.java) {
            ObjectKeyFactory.validate("/etc/passwd")
        }
    }

    @Test
    fun filenamesLosePathsAndControlCharacters() {
        assertEquals("lease.pdf", ObjectKeyFactory.sanitizeFilename("../../lease.pdf"))
        assertEquals("ab.pdf", ObjectKeyFactory.sanitizeFilename("a\u0000b.pdf"))
        assertThrows(IllegalArgumentException::class.java) {
            ObjectKeyFactory.sanitizeFilename("..")
        }
    }

    @Test
    fun declaredTypeAndChecksumAreValidated() {
        assertEquals("application/pdf", DocumentContentPolicy.requireAcceptable(" APPLICATION/PDF ", "x.pdf"))
        assertThrows(BadRequestException::class.java) {
            DocumentContentPolicy.requireAcceptable("application/x-msdownload", "x.exe")
        }
        assertEquals("a".repeat(64), DocumentContentPolicy.requireSha256("A".repeat(64)))
        assertThrows(BadRequestException::class.java) {
            DocumentContentPolicy.requireSha256("not-a-checksum")
        }
    }

    @Test
    fun signaturesMatchTheDeclaredType() {
        assertTrue(DocumentSignature.matches("application/pdf", "%PDF-1.7".toByteArray()))
        assertFalse(DocumentSignature.matches("application/pdf", "PK\u0003\u0004".toByteArray()))
        assertTrue(
            DocumentSignature.matches(
                "image/png",
                byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A),
            ),
        )
        assertFalse(DocumentSignature.matches("image/jpeg", "%PDF-1.7".toByteArray()))
    }
}
