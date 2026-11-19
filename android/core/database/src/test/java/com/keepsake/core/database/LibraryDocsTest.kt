package com.keepsake.core.database

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards the documentation promised by the library milestone. */
class LibraryDocsTest {
    private val database = File("../../../docs/DATABASE.md")
    private val architecture = File("../../../docs/03-android-architecture.md")
    private val status = File("../../../PROJECT_STATUS.md")

    @Test
    fun `the database document describes the library queries`() {
        val text = database.readText()
        assertTrue(text.contains("## Library queries"))
        assertTrue(text.contains("observeLibraryPage"))
        assertTrue(text.contains("LIMIT"))
    }

    @Test
    fun `the architecture document describes the library feature`() {
        assertTrue(
            architecture.readText().contains("### 9.2 Library feature as built (Prompt 06)"),
        )
    }

    @Test
    fun `the project status records the library milestone`() {
        val text = status.readText()
        assertTrue(text.contains("**Prompt 06** Document library"))
        assertTrue(text.contains("## Library decisions (Prompt 06)"))
        assertTrue(text.contains("## Prompt 06 limitations"))
    }

    @Test
    fun `the library documents use no en or em dashes`() {
        listOf(database, status).forEach { file ->
            assertTrue(file.name, file.readText().none { it == '\u2013' || it == '\u2014' })
        }
    }
}
