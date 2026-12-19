package com.keepsake.server.app

import com.keepsake.server.domain.storage.StorageEncryption
import java.util.Base64
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class StorageKeyRingTest {

    private fun key(seed: Int) = Base64.getEncoder().encodeToString(ByteArray(32) { (it + seed).toByte() })

    @Test
    fun aRotatedPrimaryKeyStillDecryptsPartsFromAPreviousKey() {
        val aad = StorageEncryption.associatedData(UUID.randomUUID(), 1)
        val oldPart = StorageEncryption(key(1)).encryptPart("legacy".toByteArray().inputStream(), aad)
        val ring = StorageKeyRing.parse(2, key(50), "1:${key(1)}")
        assertArrayEquals("legacy".toByteArray(), ring.decryptPart(oldPart.inputStream(), aad))
        val fresh = ring.encryptPart("fresh".toByteArray().inputStream(), aad)
        assertArrayEquals("fresh".toByteArray(), StorageKeyRing.parse(2, key(50), "1:${key(1)}").decryptPart(fresh.inputStream(), aad))
    }

    @Test
    fun aMalformedPreviousKeyListIsRejected() {
        assertThrows(IllegalArgumentException::class.java) { StorageKeyRing.parse(2, key(50), "not-a-pair") }
        assertThrows(IllegalArgumentException::class.java) { StorageKeyRing.parse(2, key(50), "2:${key(1)}") }
    }
}
