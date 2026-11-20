package com.keepsake.feature.ingest

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.io.ByteArrayInputStream
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class IngestionModuleTest {

    @Test
    fun `storage is rooted in the app files directory`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storage = IngestionModule.provideDocumentFileStorage(context)

        val staged = storage.stage(
            documentId = "d1", extension = "pdf", maxBytes = 100L,
            openStream = { ByteArrayInputStream("%PDF-1.7".toByteArray()) },
        )

        assertTrue(File(context.filesDir, staged.stagingPath).isFile)
        storage.delete(staged.stagingPath)
    }
}
