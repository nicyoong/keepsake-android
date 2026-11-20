package com.keepsake.feature.ingest.importer

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.keepsake.domain.ingest.ImportNaming
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ContentUriImportSourcesTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val sources = ContentUriImportSources(context.contentResolver)

    @Test
    fun `an unavailable provider keeps a safe name and type`() {
        val file = sources.file("content://keepsake.missing/documents/1")

        assertEquals(ImportNaming.FALLBACK_NAME, file?.displayName)
        assertNull(file?.declaredMimeType)
        assertNull(file?.declaredSizeBytes)
    }
}
