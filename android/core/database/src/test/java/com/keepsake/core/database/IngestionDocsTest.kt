package com.keepsake.core.database

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards the ingestion documentation added with the import milestone. */
class IngestionDocsTest {
    private val database = File("../../../docs/DATABASE.md").readText()
    private val architecture = File("../../../docs/03-android-architecture.md").readText()
    private val status = File("../../../PROJECT_STATUS.md").readText()

    @Test
    fun `the database document describes ingestion records`() {
        assertTrue(database.contains("## Ingestion records"))
        assertTrue(database.contains("processing_jobs"))
        assertTrue(database.contains("contentHash"))
        assertTrue(database.contains("keepsake/documents/{id}/original.pdf"))
    }

    @Test
    fun `the architecture document describes ingestion as built`() {
        assertTrue(architecture.contains("### 9.3 Ingestion as built (Prompt 07)"))
        assertTrue(architecture.contains("PrivateDocumentStorage"))
        assertTrue(architecture.contains("ReconcileIngestion"))
    }

    @Test
    fun `the project status records the ingestion milestone and its limits`() {
        assertTrue(status.contains("**Prompt 07** Document ingestion"))
        assertTrue(status.contains("## Ingestion decisions (Prompt 07)"))
        assertTrue(status.contains("## Prompt 07 limitations"))
    }

    @Test
    fun `the ingestion sections use no en or em dashes`() {
        val section = architecture.substringAfter("### 9.3 Ingestion as built (Prompt 07)")
            .substringBefore("## 10.")
        assertFalse(section.any { it == '\u2013' || it == '\u2014' })
        assertFalse(database.substringAfter("## Ingestion records").any { it == '\u2013' || it == '\u2014' })
    }
}
