package com.keepsake.core.database

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards the data layer documentation promised by the persistence milestone. */
class DatabaseDocsTest {
    private val doc = File("../../../docs/DATABASE.md")
    private val architecture = File("../../../docs/03-android-architecture.md")
    private val requiredSections = listOf(
        "## Schema version",
        "## Tables",
        "## Indexes",
        "## Sync metadata",
        "## Migrations",
        "## Limitations",
    )

    @Test
    fun `the database document has every required section`() {
        assertTrue("docs/DATABASE.md is missing", doc.exists())
        val text = doc.readText()
        requiredSections.forEach { section ->
            assertTrue("docs/DATABASE.md is missing $section", text.contains(section))
        }
        assertTrue(text.contains("Version 11"))
        assertTrue(text.contains("## Document intelligence (Prompt 09)"))
        assertTrue(text.contains("## Search index (Prompt 10)"))
        assertTrue(text.contains("## Timeline and reminders (Prompt 11)"))
        assertTrue(text.contains("## Knowledge graph (Prompt 12)"))
        assertTrue(File("../../../docs/KNOWLEDGE_GRAPH.md").readText().contains("## Principles"))
    }

    @Test
    fun `the architecture document describes the data layer as built`() {
        val text = architecture.readText()
        assertTrue(text.contains("### 9.1 Data layer as built"))
        assertTrue(text.contains("DATABASE.md"))
    }

    @Test
    fun `the project status records the persistence milestone`() {
        val text = File("../../../PROJECT_STATUS.md").readText()
        assertTrue(text.contains("**Prompt 05** Local persistence"))
        assertTrue(text.contains("## Persistence decisions (Prompt 05)"))
    }

    @Test
    fun `the project status records the next milestone and the limitations`() {
        val text = File("../../../PROJECT_STATUS.md").readText()
        assertTrue(text.contains("## Knowledge graph decisions (Prompt 12)"))
        assertTrue(text.contains("## Prompt 12 limitations"))
        assertTrue(text.contains("## Prompt 11 limitations"))
        assertTrue(text.contains("## Prompt 05 limitations"))
        assertTrue(text.contains("## Prompt 09 limitations"))
    }

    @Test
    fun `the database document uses no en or em dashes`() {
        val text = doc.readText()
        assertTrue(text.none { it == '\u2013' || it == '\u2014' })
    }
}
