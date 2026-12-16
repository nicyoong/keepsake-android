package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.keepsake.domain.assistant.AnswerConfidence
import com.keepsake.domain.assistant.AnswerStatus
import com.keepsake.domain.assistant.AssistantAnswer
import com.keepsake.domain.assistant.AssistantMessage
import com.keepsake.domain.assistant.CitationRef
import com.keepsake.domain.assistant.EvidenceSourceType
import com.keepsake.domain.assistant.MessageRole
import com.keepsake.domain.assistant.MessageStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomAssistantRepositoryTest {
    private lateinit var database: AppDatabase
    private lateinit var repository: RoomAssistantRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java)
            .allowMainThreadQueries().build()
        repository = RoomAssistantRepository(database.assistantDao()) { 100L }
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun `conversation messages and citations persist with account isolation`() = runTest {
        val conversation = repository.createConversation("acct-a", "Policy", 10L)
        val citation = CitationRef("c1", "d1", 1, "Expires on 2026-06-30", EvidenceSourceType.USER_CONFIRMED, true, 1, "f1", "field:d1:f1", "Policy A")
        val answer = AssistantAnswer("It expires on 2026-06-30 [1].", AnswerStatus.GROUNDED, AnswerConfidence.HIGH,
            citations = listOf(citation))
        val message = AssistantMessage("m1", conversation.id, MessageRole.ASSISTANT, answer.text, MessageStatus.COMPLETE, 12L, answer = answer)
        assertTrue(repository.saveAnswer("acct-a", message))
        assertFalse(repository.saveAnswer("acct-b", message))
        val stored = repository.observeMessages("acct-a", conversation.id).first().single()
        assertEquals("2026-06-30", stored.answer?.citations?.single()?.snippet?.substringAfter("on "))
        assertEquals(1, database.assistantDao().citations("m1").size)
        assertTrue(repository.observeMessages("acct-b", conversation.id).first().isEmpty())
        assertTrue(repository.deleteConversation("acct-b", conversation.id).not())
        assertTrue(repository.deleteConversation("acct-a", conversation.id))
        assertTrue(repository.observeConversations("acct-a").first().isEmpty())
    }
}
