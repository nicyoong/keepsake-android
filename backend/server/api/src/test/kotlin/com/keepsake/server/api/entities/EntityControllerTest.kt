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
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

class EntityControllerTest {

    private val entities = mockk<EntityService>()
    private lateinit var mvc: MockMvc
    private val owner = UUID.randomUUID()
    private val id = UUID.randomUUID()
    private val now = Instant.parse("2026-01-01T10:00:00Z")
    private val entity = EntityRecord(
        id = id,
        ownerId = owner,
        kind = EntityKind.ORG,
        canonicalName = "Acme Ltd",
        normalizedName = "acme ltd",
        aliases = listOf("ACME"),
        confidence = 0.9f,
        createdAt = now,
        updatedAt = now,
    )

    @BeforeEach
    fun setUp() {
        mvc = TestMvc.build(EntityController(entities))
    }

    private fun principal() = UsernamePasswordAuthenticationToken(owner.toString(), null)

    @Test
    fun createReturnsCreated() {
        every { entities.create(owner, any(), any()) } returns entity
        mvc.perform(
            post("/api/v1/entities")
                .principal(principal())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"kind":"ORG","canonicalName":"Acme Ltd","aliases":["ACME"],"confidence":0.9}""")
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.canonicalName").value("Acme Ltd"))
            .andExpect(jsonPath("$.normalizedName").doesNotExist())
    }

    @Test
    fun duplicateNameReturnsConflict() {
        every { entities.create(owner, any(), any()) } throws
            ConflictException("ENTITY_ALREADY_EXISTS", "An entity with this kind and name already exists")
        mvc.perform(
            post("/api/v1/entities")
                .principal(principal())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"kind":"ORG","canonicalName":"Acme Ltd"}""")
        )
            .andExpect(status().isConflict)
            .andExpect(jsonPath("$.code").value("ENTITY_ALREADY_EXISTS"))
    }

    @Test
    fun anotherAccountsEntityIsNotFound() {
        every { entities.get(owner, id) } throws NotFoundException("ENTITY_NOT_FOUND", "Entity not found")
        mvc.perform(get("/api/v1/entities/$id").principal(principal()))
            .andExpect(status().isNotFound)
    }

    @Test
    fun archiveReturnsNoContent() {
        every { entities.archive(owner, id, any()) } returns true
        mvc.perform(delete("/api/v1/entities/$id").principal(principal()))
            .andExpect(status().isNoContent)
        verify { entities.archive(owner, id, any()) }
    }

    @Test
    fun confidenceOutOfRangeIsRejected() {
        mvc.perform(
            post("/api/v1/entities")
                .principal(principal())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"kind":"ORG","canonicalName":"Acme","confidence":2.0}""")
        ).andExpect(status().isBadRequest)
    }
}
