package com.keepsake.server.persistence.sync

import com.fasterxml.jackson.databind.ObjectMapper
import com.keepsake.server.domain.sync.SyncOutcome
import org.springframework.stereotype.Component

/** Stores the exact original outcome so a repeated operation returns the same result. */
@Component
class SyncOutcomeCodec(private val mapper: ObjectMapper) {

    fun encode(outcome: SyncOutcome): String = mapper.writeValueAsString(outcome)

    fun decode(json: String): SyncOutcome = mapper.readValue(json, SyncOutcome::class.java)
}
