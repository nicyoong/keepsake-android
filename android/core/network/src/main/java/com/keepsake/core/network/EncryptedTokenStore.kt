package com.keepsake.core.network

import java.util.Base64

/** Encrypts the token pair before it reaches persistent storage. */
interface SecretCipher {
    fun encrypt(plain: ByteArray): ByteArray
    fun decrypt(cipherText: ByteArray): ByteArray
}
interface TokenStorage {
    fun read(): String?
    fun write(value: String)
    fun clear()
}
/** Stores tokens encrypted. An undecryptable record is cleared so the user signs in again. */
class EncryptedTokenStore(private val storage: TokenStorage, private val cipher: SecretCipher) : TokenStore {
    @Volatile private var access: String? = null
    @Volatile private var refresh: String? = null
    init { load() }
    override fun accessToken(): String? = access
    override fun refreshToken(): String? = refresh
    @Synchronized
    override fun update(accessToken: String, refreshToken: String) {
        access = accessToken; refresh = refreshToken
        storage.write(Base64.getEncoder().encodeToString(cipher.encrypt("$accessToken\n$refreshToken".toByteArray())))
    }
    @Synchronized
    override fun clear() { access = null; refresh = null; storage.clear() }
    @Synchronized
    private fun load() {
        val stored = storage.read() ?: return
        try {
            val parts = String(cipher.decrypt(Base64.getDecoder().decode(stored))).split('\n', limit = 2)
            if (parts.size == 2) { access = parts[0]; refresh = parts[1] } else storage.clear()
        } catch (failure: Exception) {
            access = null; refresh = null; storage.clear()
        }
    }
}
