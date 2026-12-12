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
