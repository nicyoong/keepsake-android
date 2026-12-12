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
