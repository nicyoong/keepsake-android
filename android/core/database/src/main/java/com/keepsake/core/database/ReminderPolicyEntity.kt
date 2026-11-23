package com.keepsake.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A user deviation from the default reminder leads for one category. A missing row means
 * the built in default applies, so no seeded configuration is required.
 */
@Entity(tableName = "reminder_policies")
data class ReminderPolicyEntity(
    @PrimaryKey val category: String,
    val leadDays: String,
    val enabled: Boolean,
    val updatedAt: Long,
)
