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
import org.springframework.http.MediaType
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

class RelationshipControllerTest {

    private val relationships = mockk<RelationshipService>()
    private lateinit var mvc: MockMvc
    private val owner = UUID.randomUUID()
    private val id = UUID.randomUUID()
    private val documentId = UUID.randomUUID()
