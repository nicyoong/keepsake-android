package com.keepsake.server.domain.storage

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * AES-256-GCM for stored objects with a versioned key ring. Every part carries its key id
 * and a random 96 bit nonce, so rotation keeps old parts readable and a nonce is never
 * reused with the same key. Associated data binds a part to its session and part number.
 */
class StorageEncryption private constructor(
    private val primaryKeyId: Int,
    keyEntries: List<Pair<Int, SecretKeySpec>>,
) {
    private val keys: Map<Int, SecretKeySpec> = keyEntries.toMap()
    /** One key, compatible with parts written before key ids existed. */
    constructor(keyBase64: String) : this(
        PRIMARY_KEY_ID,
        listOf(PRIMARY_KEY_ID to decodeKey(keyBase64), LEGACY_KEY_ID to decodeKey(keyBase64)),
    )
    /** A primary key for new writes plus old keys kept for decryption during rotation. */
    constructor(primaryKeyId: Int, keyById: Map<Int, String>) : this(
        primaryKeyId,
        keyById.map { (id, value) -> id to decodeKey(value) },
    )
    init {
        require(primaryKeyId in 1..255) { "Storage encryption key id must be 1 to 255" }
        require(keys.containsKey(primaryKeyId)) { "Storage encryption primary key id must exist in the ring" }
        require(keys.keys.all { it in 0..255 }) { "Storage encryption key id must be 0 to 255" }
    }
    /** Bounded because a caller passes one upload part, never a whole document. */
    fun encryptPart(content: InputStream, associatedData: ByteArray): ByteArray {
        val nonce = ByteArray(NONCE_BYTES)
        random.nextBytes(nonce)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, keys.getValue(primaryKeyId), GCMParameterSpec(TAG_BITS, nonce))
        cipher.updateAAD(associatedData)
        val output = ByteArrayOutputStream()
        output.write(VERSION_KEYED.toInt())
        output.write(primaryKeyId)
        output.write(nonce)
        output.write(cipher.doFinal(content.readBytes()))
        return output.toByteArray()
    }

    /** Decrypts one part and checks its authentication tag before returning bytes. */
    fun decryptPart(content: InputStream, associatedData: ByteArray): ByteArray {
        val cipher = decryptCipher(content, associatedData)
        return try {
            cipher.doFinal(content.readBytes())
        } catch (failure: javax.crypto.AEADBadTagException) {
            throw IntegrityException("Encrypted part failed authentication", failure)
        }
    }
    /** Returns a stream that decrypts one part as it is read. */
    fun decryptingStream(content: InputStream, associatedData: ByteArray): InputStream =
        CipherInputStream(content, decryptCipher(content, associatedData))

    /** Decrypts one part into [out] and returns the plaintext byte count. */
    fun decryptTo(content: InputStream, associatedData: ByteArray, out: OutputStream): Long {
        val cipher = decryptCipher(content, associatedData)
        var total = 0L
        val buffer = ByteArray(BUFFER_BYTES)
        CipherInputStream(content, cipher).use { input ->
            while (true) {
                val read = try {
                    input.read(buffer)
                } catch (failure: Exception) {
                    if (failure is javax.crypto.AEADBadTagException ||
                        failure.cause is javax.crypto.AEADBadTagException
                    ) {
                        throw IntegrityException("Encrypted part failed authentication", failure)
                    }
                    throw failure
                }
                if (read < 0) break
                out.write(buffer, 0, read)
                total += read
            }
        }
        return total
    }

    private fun decryptCipher(content: InputStream, associatedData: ByteArray): Cipher {
        val version = content.read()
        val keyId = when (version) {
            VERSION_LEGACY.toInt() -> LEGACY_KEY_ID
            VERSION_KEYED.toInt() -> content.read().also { require(it >= 0) { "Malformed encrypted part" } }
            else -> throw IllegalArgumentException("Malformed encrypted part")
        }
        val nonce = content.readNBytes(NONCE_BYTES)
        require(nonce.size == NONCE_BYTES) { "Malformed encrypted part" }
        val key = keys[keyId] ?: throw IntegrityException("Unknown storage encryption key id $keyId")
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, nonce))
        cipher.updateAAD(associatedData)
        return cipher
    }

    companion object {
        const val ALGORITHM = "AES-256-GCM"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val TAG_BITS = 128
        private const val NONCE_BYTES = 12
        private const val PRIMARY_KEY_ID = 1
        private const val LEGACY_KEY_ID = 0
        private const val VERSION_LEGACY: Byte = 1
        private const val VERSION_KEYED: Byte = 2
        private const val BUFFER_BYTES = 8192
        private val random = SecureRandom()

        fun associatedData(sessionId: java.util.UUID, partNumber: Int): ByteArray =
            "$sessionId:$partNumber".toByteArray(Charsets.UTF_8)

        private fun decodeKey(keyBase64: String): SecretKeySpec {
            val bytes = runCatching { Base64.getDecoder().decode(keyBase64) }.getOrElse {
                throw IllegalArgumentException("Storage encryption key must be base64")
            }
            require(bytes.size == 32) { "Storage encryption key must be 32 bytes" }
            return SecretKeySpec(bytes, "AES")
        }
    }
}

class IntegrityException(message: String, cause: Throwable? = null) : IllegalStateException(message, cause)
