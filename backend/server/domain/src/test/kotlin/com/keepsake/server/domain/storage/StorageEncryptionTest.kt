package com.keepsake.server.domain.storage

import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class StorageEncryptionTest {

    private val encryption = StorageEncryption(StorageTestData.key())
    private val aad = StorageEncryption.associatedData(UUID.randomUUID(), 1)

    @Test
    fun aPartRoundTripsAndKeepsTheNonceUnique() {
        val plain = "keepsake document bytes".toByteArray()
        val first = encryption.encryptPart(plain.inputStream(), aad)
        val second = encryption.encryptPart(plain.inputStream(), aad)
        assertNotEquals(first.toList(), second.toList())
        assertArrayEquals(plain, encryption.decryptPart(first.inputStream(), aad))
    }

    @Test
    fun aDifferentKeyCannotDecryptThePart() {
        val other = StorageEncryption(
            Base64.getEncoder().encodeToString(ByteArray(32) { (it + 99).toByte() }),
        )
        val encrypted = encryption.encryptPart("secret".toByteArray().inputStream(), aad)
        assertThrows(Exception::class.java) {
            other.decryptPart(encrypted.inputStream(), aad)
        }
    }

    @Test
    fun aModifiedCiphertextFailsAuthentication() {
        val encrypted = encryption.encryptPart("secret".toByteArray().inputStream(), aad)
        encrypted[encrypted.lastIndex] = (encrypted.last() + 1).toByte()
        assertThrows(Exception::class.java) {
            encryption.decryptPart(encrypted.inputStream(), aad)
        }
    }

    @Test
    fun aWrongAssociatedDataFailsAuthentication() {
        val encrypted = encryption.encryptPart("secret".toByteArray().inputStream(), aad)
        assertThrows(Exception::class.java) {
            encryption.decryptPart(
                encrypted.inputStream(),
                StorageEncryption.associatedData(UUID.randomUUID(), 2),
            )
        }
    }

    @Test
    fun decryptToReturnsThePlaintextSize() {
        val output = ByteArrayOutputStream()
        val encrypted = encryption.encryptPart("12345".toByteArray().inputStream(), aad)
        val written = encryption.decryptTo(encrypted.inputStream(), aad, output)
        assertTrue(written == 5L)
        assertArrayEquals("12345".toByteArray(), output.toByteArray())
    }

    @Test
    fun aKeyThatIsNotBase64IsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            StorageEncryption("not base64!")
        }
    }

    @Test
    fun aMalformedHeaderIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            encryption.decryptPart(ByteArray(3).inputStream(), aad)
        }
        assertThrows(IllegalArgumentException::class.java) {
            encryption.decryptTo(ByteArray(3).inputStream(), aad, ByteArrayOutputStream())
        }
    }

    @Test
    fun decryptToRejectsATamperedPart() {
        val encrypted = encryption.encryptPart("secret".toByteArray().inputStream(), aad)
        encrypted[encrypted.lastIndex] = (encrypted.last() + 1).toByte()
        assertThrows(IntegrityException::class.java) {
            encryption.decryptTo(encrypted.inputStream(), aad, ByteArrayOutputStream())
        }
    }

    @Test
    fun aRotatedKeyRingDecryptsOldPartsAndRejectsAnUnknownKeyId() {
        val oldKey = StorageTestData.key(); val newKey = Base64.getEncoder().encodeToString(ByteArray(32) { (it + 7).toByte() })
        val rotated = StorageEncryption(2, mapOf(1 to oldKey, 2 to newKey))
        val oldPart = encryption.encryptPart("old bytes".toByteArray().inputStream(), aad)
        val fresh = rotated.encryptPart("new bytes".toByteArray().inputStream(), aad)
        assertArrayEquals("old bytes".toByteArray(), rotated.decryptPart(oldPart.inputStream(), aad))
        assertArrayEquals("new bytes".toByteArray(), rotated.decryptPart(fresh.inputStream(), aad))
        assertThrows(IntegrityException::class.java) { StorageEncryption(newKey).decryptPart(fresh.inputStream(), aad) }
    }

    @Test
    fun aShortKeyIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            StorageEncryption(Base64.getEncoder().encodeToString(ByteArray(16)))
        }
    }
}
