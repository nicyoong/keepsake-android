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
    private val entityId = UUID.randomUUID()
    private val now = Instant.parse("2026-01-01T10:00:00Z")
    private val relationship = RelationshipRecord(
        id = id,
        ownerId = owner,
        sourceType = NodeType.DOCUMENT,
        sourceId = documentId,
        targetType = NodeType.ENTITY,
        targetId = entityId,
        relationshipType = RelationshipType.REFERENCES,
        confidence = 0.8f,
        documentId = documentId,
        createdAt = now,
        updatedAt = now,
    )

    @BeforeEach
    fun setUp() {
        mvc = TestMvc.build(RelationshipController(relationships))
    }

    private fun principal() = UsernamePasswordAuthenticationToken(owner.toString(), null)

    @Test
    fun createKeepsTheDirectionAndTypes() {
        every { relationships.create(owner, any(), any()) } returns relationship
        mvc.perform(
            post("/api/v1/relationships")
                .principal(principal())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"sourceType":"DOCUMENT","sourceId":"$documentId","targetType":"ENTITY",
                       "targetId":"$entityId","relationshipType":"REFERENCES","confidence":0.8}"""
                )
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.sourceType").value("DOCUMENT"))
            .andExpect(jsonPath("$.targetType").value("ENTITY"))
            .andExpect(jsonPath("$.relationshipType").value("REFERENCES"))
    }

    @Test
    fun anEndpointOwnedByAnotherAccountIsForbidden() {
        every { relationships.create(owner, any(), any()) } throws
            ForbiddenException("RELATIONSHIP_ENDPOINT_NOT_OWNED", "Both relationship endpoints must be records you own")
        mvc.perform(
            post("/api/v1/relationships")
                .principal(principal())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"sourceType":"DOCUMENT","sourceId":"$documentId","targetType":"ENTITY",
                       "targetId":"$entityId","relationshipType":"REFERENCES"}"""
                )
        )
            .andExpect(status().isForbidden)
            .andExpect(jsonPath("$.code").value("RELATIONSHIP_ENDPOINT_NOT_OWNED"))
    }

    @Test
    fun missingRequiredEndpointIsAValidationFailure() {
        mvc.perform(
            post("/api/v1/relationships")
                .principal(principal())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"sourceType":"DOCUMENT","relationshipType":"REFERENCES"}""")
        ).andExpect(status().isBadRequest)
    }

    @Test
    fun anotherAccountsRelationshipIsNotFound() {
        every { relationships.get(owner, id) } throws
            NotFoundException("RELATIONSHIP_NOT_FOUND", "Relationship not found")
        mvc.perform(get("/api/v1/relationships/$id").principal(principal()))
            .andExpect(status().isNotFound)
    }

    @Test
    fun deleteReturnsNoContent() {
        every { relationships.delete(owner, id) } returns true
        mvc.perform(delete("/api/v1/relationships/$id").principal(principal()))
            .andExpect(status().isNoContent)
        verify { relationships.delete(owner, id) }
    }
}
