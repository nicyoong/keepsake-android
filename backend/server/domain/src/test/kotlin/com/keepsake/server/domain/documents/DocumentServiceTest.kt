package com.keepsake.server.domain.documents

import com.keepsake.server.common.ConflictException
import com.keepsake.server.common.ForbiddenException
import com.keepsake.server.common.NotFoundException
import com.keepsake.server.common.PageResult
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DocumentServiceTest {

    private val now = Instant.parse("2026-01-01T10:00:00Z")
