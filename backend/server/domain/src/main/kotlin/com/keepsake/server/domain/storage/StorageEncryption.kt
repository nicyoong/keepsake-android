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
 * AES-256-GCM for stored objects. A random 96 bit nonce is written in front of every
 * encrypted part, so a nonce is never reused with the same key. Callers pass associated
 * data that binds a part to its upload session and part number. The key is configured
 * outside the source tree.
 */
class StorageEncryption(keyBase64: String) {

    private val key: SecretKeySpec

    init {
        val bytes = runCatching { Base64.getDecoder().decode(keyBase64) }.getOrElse {
            throw IllegalArgumentException("Storage encryption key must be base64")
        }
        require(bytes.size == 32) { "Storage encryption key must be 32 bytes" }
        key = SecretKeySpec(bytes, "AES")
    }

    /** Bounded because a caller passes one upload part, never a whole document. */
    fun encryptPart(content: InputStream, associatedData: ByteArray): ByteArray {
        val nonce = ByteArray(NONCE_BYTES)
        random.nextBytes(nonce)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, nonce))
        cipher.updateAAD(associatedData)
        val output = ByteArrayOutputStream()
        output.write(VERSION.toInt())
        output.write(nonce)
        copy(cipher.update(content.readBytes()), output)
        copy(cipher.doFinal(), output)
        return output.toByteArray()
    }

    /** Decrypts one part and checks its authentication tag before returning bytes. */
    fun decryptPart(content: InputStream, associatedData: ByteArray): ByteArray {
        val header = content.readNBytes(HEADER_BYTES)
        require(header.size == HEADER_BYTES && header[0] == VERSION) { "Malformed encrypted part" }
        val nonce = header.copyOfRange(1, HEADER_BYTES)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, nonce))
        cipher.updateAAD(associatedData)
        return try {
            cipher.doFinal(content.readBytes())
        } catch (failure: javax.crypto.AEADBadTagException) {
            throw IntegrityException("Encrypted part failed authentication", failure)
        }
    }

    /** Decrypts one part into [out] and returns the plaintext byte count. */
    fun decryptTo(content: InputStream, associatedData: ByteArray, out: OutputStream): Long {
        val header = content.readNBytes(HEADER_BYTES)
        require(header.size == HEADER_BYTES && header[0] == VERSION) { "Malformed encrypted part" }
        val nonce = header.copyOfRange(1, HEADER_BYTES)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, nonce))
        cipher.updateAAD(associatedData)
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

    private fun copy(bytes: ByteArray, output: ByteArrayOutputStream) {
        output.write(bytes)
    }

    companion object {
        const val ALGORITHM = "AES-256-GCM"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val TAG_BITS = 128
        private const val NONCE_BYTES = 12
        private const val HEADER_BYTES = 13
        private const val VERSION: Byte = 1
        private const val BUFFER_BYTES = 8192
        private val random = SecureRandom()

        fun associatedData(sessionId: java.util.UUID, partNumber: Int): ByteArray =
            "$sessionId:$partNumber".toByteArray(Charsets.UTF_8)
    }
}

class IntegrityException(message: String, cause: Throwable? = null) : IllegalStateException(message, cause)
