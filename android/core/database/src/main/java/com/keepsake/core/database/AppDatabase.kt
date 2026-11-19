package com.keepsake.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

@Database(
    entities = [
        DocumentEntity::class,
        ChunkEntity::class,
        EntityRecord::class,
        TagEntity::class,
        TaggingEntity::class,
        RelationEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun documentDao(): DocumentDao
    abstract fun chunkDao(): ChunkDao
    abstract fun chunkFtsDao(): ChunkFtsDao

    companion object {
        const val NAME = "keepsake.db"
    }
}
