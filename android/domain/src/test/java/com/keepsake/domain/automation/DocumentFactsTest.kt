package com.keepsake.domain.automation

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentFactsTest {
    @Test
    fun `facts keep confirmed values separate from extracted values`() {
        val facts = DocumentFacts(
            accountId = "acct-a", documentId = "d1", category = "INSURANCE",
            dates = mapOf("expiration_date" to LocalDate.of(2026, 6, 15)),
            confirmedDates = setOf("expiration_date"),
        )
        assertEquals(LocalDate.of(2026, 6, 15), facts.dates["expiration_date"])
        assertTrue("expiration_date" in facts.confirmedDates)
        assertFalse("coverage_end" in facts.confirmedDates)
        assertEquals("ACTIVE", facts.documentStatus)
        assertEquals("UNKNOWN", facts.copy(category = "UNKNOWN").category)
    }
}
