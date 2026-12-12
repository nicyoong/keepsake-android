package com.keepsake.core.network

import com.keepsake.core.model.DocType
import com.keepsake.core.model.EntityKind
import com.keepsake.core.model.IngestState
import java.time.Instant
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class RemoteMappingTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
