package com.keepsake.server.app

import com.keepsake.server.domain.storage.StorageEncryption

/** Parses the storage key ring from configuration. Rotate by adding a new primary key id. */
object StorageKeyRing {

    fun parse(primaryKeyId: Int, primaryKey: String, previous: String): StorageEncryption {
        val entries = linkedMapOf<Int, String>()
        previous.split(',').map { it.trim() }.filter { it.isNotEmpty() }.forEach { item ->
            val parts = item.split(':', limit = 2)
            val id = parts.firstOrNull()?.toIntOrNull()
            require(parts.size == 2 && id != null) { "Previous storage keys must use id:base64 pairs" }
            entries[id] = parts[1]
        }
        require(!entries.containsKey(primaryKeyId)) { "Previous storage keys must not reuse the primary key id" }
        entries[primaryKeyId] = primaryKey
        return StorageEncryption(primaryKeyId, entries)
    }
}
