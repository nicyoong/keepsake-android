package com.keepsake.server.api.entities

import com.keepsake.server.api.TestMvc

import com.keepsake.server.common.ConflictException
import com.keepsake.server.common.NotFoundException
import com.keepsake.server.domain.entities.EntityKind
import com.keepsake.server.domain.entities.EntityRecord
import com.keepsake.server.domain.entities.EntityService
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
