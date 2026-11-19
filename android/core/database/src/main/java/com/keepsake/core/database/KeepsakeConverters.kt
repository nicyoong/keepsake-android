package com.keepsake.core.database

import androidx.room.TypeConverter
import java.time.LocalDate

/**
 * Date only values are stored as ISO-8601 text so they keep no time zone or instant.
 * Persisted instants stay as UTC epoch milliseconds and need no converter.
 */
class KeepsakeConverters {
    @TypeConverter
    fun fromLocalDate(value: LocalDate?): String? = value?.toString()

    @TypeConverter
    fun toLocalDate(value: String?): LocalDate? = value?.let(LocalDate::parse)
}
