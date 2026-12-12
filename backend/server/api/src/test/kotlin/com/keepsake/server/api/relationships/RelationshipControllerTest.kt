package com.keepsake.server.api.relationships

import com.keepsake.server.api.TestMvc

import com.keepsake.server.common.ForbiddenException
import com.keepsake.server.common.NotFoundException
import com.keepsake.server.domain.relationships.NodeType
import com.keepsake.server.domain.relationships.RelationshipRecord
import com.keepsake.server.domain.relationships.RelationshipService
import com.keepsake.server.domain.relationships.RelationshipType
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
