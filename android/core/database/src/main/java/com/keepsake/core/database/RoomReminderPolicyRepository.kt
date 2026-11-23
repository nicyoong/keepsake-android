package com.keepsake.core.database

import com.keepsake.domain.timeline.EventCategory
import com.keepsake.domain.timeline.ReminderPolicy
import com.keepsake.domain.timeline.ReminderPolicyRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Persists reminder leads per category. Only categories the user changed have a row, so
 * the built in defaults apply to everything else and a future default change is visible
 * without a migration.
 */
@Singleton
class RoomReminderPolicyRepository @Inject constructor(
    private val dao: ReminderDao,
) : ReminderPolicyRepository {

    override fun observe(): Flow<ReminderPolicy> = dao.observePolicies().map { it.toPolicy() }

    override suspend fun current(): ReminderPolicy = dao.policies().toPolicy()

    override suspend fun save(policy: ReminderPolicy, at: Long): Boolean = runCatching {
        val rows = EventCategory.entries.map { category ->
            ReminderPolicyEntity(
                category = category.name,
                leadDays = encodeLeads(policy.leads[category].orEmpty()) ?: "",
                enabled = category in policy.enabledCategories,
                updatedAt = at,
            )
        }
        dao.upsertPolicies(rows)
    }.isSuccess
}

private fun List<ReminderPolicyEntity>.toPolicy(): ReminderPolicy {
    if (isEmpty()) return ReminderPolicy()
    var policy = ReminderPolicy()
    for (row in this) {
        val category = EventCategory.entries.firstOrNull { it.name == row.category } ?: continue
        policy = policy
            .withLeads(category, decodeLeads(row.leadDays).orEmpty())
            .withEnabled(category, row.enabled)
    }
    return policy
}
