package com.keepsake.core.network

import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class EncryptedTokenStoreTest {
    private class MemoryStorage : TokenStorage {
        var value: String? = null
        override fun read() = value
        override fun write(value: String) { this.value = value }
        override fun clear() { value = null }
    }
    private class AesCipher : SecretCipher {
        private val key = SecretKeySpec(ByteArray(32) { (it + 1).toByte() }, "AES")
        override fun encrypt(plain: ByteArray): ByteArray {
            val iv = ByteArray(12).also { java.security.SecureRandom().nextBytes(it) }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv)); return iv + cipher.doFinal(plain)
        }
        override fun decrypt(cipherText: ByteArray): ByteArray {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, cipherText.copyOfRange(0, 12)))
            return cipher.doFinal(cipherText.copyOfRange(12, cipherText.size))
        }
    }
    @Test fun tokensRoundTripEncryptedAndReloadFromStorage() {
        val storage = MemoryStorage(); val store = EncryptedTokenStore(storage, AesCipher())
        store.update("access-secret", "refresh-secret")
        assertFalse(storage.value!!.contains("access-secret")); assertFalse(storage.value!!.contains("refresh-secret"))
        val reloaded = EncryptedTokenStore(storage, AesCipher())
        assertEquals("access-secret", reloaded.accessToken()); assertEquals("refresh-secret", reloaded.refreshToken())
        reloaded.clear(); assertNull(reloaded.accessToken()); assertNull(storage.value)
    }
    @Test fun corruptCiphertextIsClearedAndGivesNoToken() {
        val storage = MemoryStorage().apply { value = "bm90LWEtdG9rZW4=" }
        assertNull(EncryptedTokenStore(storage, AesCipher()).accessToken()); assertNull(storage.value)
    }
}
