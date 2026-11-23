package com.keepsake.core.database

import com.keepsake.domain.intelligence.ReviewStatus
import com.keepsake.domain.timeline.EventDraft
import com.keepsake.domain.timeline.EventTiming
import com.keepsake.domain.timeline.TimelineEventEditor
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Writes user created and user edited events. Editing a machine event records the user
 * status so a later reprocessing run keeps the change, and every link rewrite happens in
 * the same transaction as the event update.
 */
@Singleton
class RoomTimelineEventEditor @Inject constructor(
    private val database: AppDatabase,
    private val events: TimelineEventDao,
) : TimelineEventEditor {

    override suspend fun create(draft: EventDraft, at: Long): String? = runCatching {
        val id = "event:user:${UUID.randomUUID()}"
        database.writeTransaction {
            events.upsert(draft.toEntity(id, at))
            events.insertLinks(draft.links(id, at))
        }
        id
    }.getOrNull()

    override suspend fun update(id: String, draft: EventDraft, at: Long): Boolean =
        database.writeTransactionResult {
            val existing = events.byId(id) ?: return@writeTransactionResult false
            val status = if (existing.userCreated) {
                ReviewStatus.CONFIRMED.name
            } else {
                ReviewStatus.EDITED.name
            }
            val changed = events.updateFields(
                id = id,
                title = draft.title,
                description = draft.description,
                category = draft.category.name,
                eventType = existing.eventType,
                eventDate = (draft.timing as? EventTiming.DateOnly)?.date,
                startAt = (draft.timing as? EventTiming.Timed)?.start?.toEpochMilli(),
                endAt = (draft.timing as? EventTiming.Timed)?.end?.toEpochMilli(),
                allDay = draft.timing.allDay,
                zone = (draft.timing as? EventTiming.Timed)?.zone?.id,
                leads = encodeLeads(draft.reminderLeadDays),
                status = status,
                at = at,
            ) > 0
            if (changed) {
                events.deleteLinks(id)
                events.insertLinks(draft.links(id, at))
            }
            changed
        }

    override suspend fun complete(id: String, at: Long): Boolean =
        events.setCompleted(id, at) > 0

    override suspend fun reopen(id: String, at: Long): Boolean =
        events.clearCompleted(id, at) > 0

    override suspend fun dismiss(id: String, at: Long): Boolean =
        events.setDismissed(id, at) > 0

    override suspend fun confirm(id: String, at: Long): Boolean =
        events.setVerification(id, ReviewStatus.CONFIRMED.name, at) > 0

    override suspend fun reject(id: String, at: Long): Boolean =
        events.setVerification(id, ReviewStatus.REJECTED.name, at) > 0
}
