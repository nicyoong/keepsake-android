package com.keepsake.server.domain.storage

import java.io.InputStream
import java.io.OutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.UUID

/**
 * Durable object storage on a local disk. It is a real provider, used for local
 * development and tests, and it implements the same contract as the S3 provider. Keys
 * are validated before a path is built, so a key can never escape [root].
 */
class FileSystemStorageProvider(private val root: Path) : StorageProvider {

    private val staging: Path = root.resolve(".uploads")

    init {
        Files.createDirectories(root)
        Files.createDirectories(staging)
    }

    override val name: String = "filesystem"

    override fun put(key: String, content: InputStream, size: Long, contentType: String): StorageObjectMetadata {
        val target = pathFor(key)
        Files.createDirectories(target.parent)
        val temp = Files.createTempFile(target.parent, ".part-", ".tmp")
        try {
            content.use { input -> Files.newOutputStream(temp).use { output -> input.copyTo(output) } }
            if (Files.size(temp) != size) throw IntegrityException("The stored object has the wrong size")
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } finally {
            Files.deleteIfExists(temp)
        }
        return StorageObjectMetadata(key, size, contentType)
    }

    override fun initiateMultipart(key: String, contentType: String): String {
        ObjectKeyFactory.validate(key)
        val ref = UUID.randomUUID().toString()
        Files.createDirectories(staging.resolve(ref))
        Files.writeString(staging.resolve(ref).resolve("key"), key)
        return ref
    }

    override fun uploadPart(
        uploadRef: String,
        key: String,
        partNumber: Int,
        content: InputStream,
        size: Long,
    ): String {
        val directory = staging.resolve(uploadRef)
        if (!Files.isDirectory(directory)) throw IllegalStateException("Unknown upload")
        val part = directory.resolve("%05d.part".format(partNumber))
        val temp = Files.createTempFile(directory, ".part-", ".tmp")
        try {
            content.use { input -> Files.newOutputStream(temp).use { output -> input.copyTo(output) } }
            if (Files.size(temp) != size) throw IntegrityException("The part has the wrong size")
            Files.move(temp, part, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } finally {
            Files.deleteIfExists(temp)
        }
        return "fs-$partNumber-$size"
    }

    override fun completeMultipart(
        uploadRef: String,
        key: String,
        parts: List<StoragePart>,
    ): StorageObjectMetadata {
        val directory = staging.resolve(uploadRef)
        val target = pathFor(key)
        Files.createDirectories(target.parent)
        val temp = Files.createTempFile(target.parent, ".complete-", ".tmp")
        try {
            Files.newOutputStream(temp).use { output ->
                for (part in parts.sortedBy { it.partNumber }) {
                    val file = directory.resolve("%05d.part".format(part.partNumber))
                    if (!Files.isRegularFile(file)) throw IntegrityException("A part is missing")
                    Files.newInputStream(file).use { it.copyTo(output) }
                }
            }
            val size = Files.size(temp)
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            deleteDirectory(directory)
            return StorageObjectMetadata(key, size, "application/octet-stream")
        } finally {
            Files.deleteIfExists(temp)
        }
    }

    override fun cancelMultipart(uploadRef: String, key: String) {
        deleteDirectory(staging.resolve(uploadRef))
    }

    override fun open(key: String, offset: Long, length: Long?): InputStream {
        val stream = Files.newInputStream(pathFor(key))
        if (offset > 0) stream.skipNBytes(offset)
        return if (length == null) stream else BoundedInputStream(stream, length)
    }

    override fun metadata(key: String): StorageObjectMetadata? {
        val file = pathFor(key)
        if (!Files.isRegularFile(file)) return null
        return StorageObjectMetadata(key, Files.size(file), "application/octet-stream")
    }

    override fun delete(key: String) {
        Files.deleteIfExists(pathFor(key))
    }

    override fun exists(key: String): Boolean = Files.isRegularFile(pathFor(key))

    private fun pathFor(key: String): Path {
        val clean = ObjectKeyFactory.validate(key)
        val path = root.resolve(clean).normalize()
        if (!path.startsWith(root.normalize())) throw IllegalArgumentException("Invalid object key")
        return path
    }

    private fun deleteDirectory(directory: Path) {
        if (!Files.isDirectory(directory)) return
        Files.walk(directory).sorted(Comparator.reverseOrder()).forEach { Files.deleteIfExists(it) }
    }

    private class BoundedInputStream(private val source: InputStream, private var remaining: Long) :
        InputStream() {
        override fun read(): Int {
            if (remaining <= 0) return -1
            val value = source.read()
            if (value >= 0) remaining -= 1
            return value
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (remaining <= 0) return -1
            val read = source.read(b, off, minOf(len.toLong(), remaining).toInt())
            if (read > 0) remaining -= read
            return read
        }

        override fun close() = source.close()
    }
}

/** Writes to a sink and reports each chunk, used by streaming callers. */
internal fun InputStream.copyToWithProgress(output: OutputStream, onChunk: (Long) -> Unit): Long {
    var total = 0L
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    while (true) {
        val read = read(buffer)
        if (read < 0) break
        output.write(buffer, 0, read)
        total += read
        onChunk(total)
    }
    return total
}
