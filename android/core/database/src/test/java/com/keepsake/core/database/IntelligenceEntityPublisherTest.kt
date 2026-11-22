package com.keepsake.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.keepsake.core.model.EntityKind
import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.RecognizedEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class IntelligenceEntityPublisherTest {
    private val db by lazy {
        Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java,
        ).build()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `the same entity is reused across documents`() = runTest {
        db.documentDao().upsertAll(listOf(doc("d1"), doc("d2")))
        val entity = RecognizedEntity(EntityKind.ORG, "Acme Berhad", "acme berhad", 2, Confidence.HIGH)
        publishRecognizedEntity(db.entityDao(), db.documentEntityDao(), "d1", entity, 1_000L)
        publishRecognizedEntity(db.entityDao(), db.documentEntityDao(), "d2", entity, 1_000L)
        assertEquals(1, db.entityDao().observeByType("ORG").first().size)
        assertEquals(1, db.documentEntityDao().countForDocument("d1"))
    }
}
