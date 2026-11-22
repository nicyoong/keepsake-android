package com.keepsake.domain.intelligence

import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultClassificationRulesTest {

    private fun rulesFor(category: DocumentCategory) =
        DefaultClassificationRules.all.filter { it.category == category }

    @Test
    fun `every specialized category has a strong rule`() {
        val specialized = DocumentCategory.entries -
            setOf(DocumentCategory.GENERAL, DocumentCategory.UNKNOWN)
        specialized.forEach { category ->
            assertTrue("no strong rule for $category", rulesFor(category).any { it.weight == 3 })
        }
    }

    @Test
    fun `rule names are unique and weights are in range`() {
        val names = DefaultClassificationRules.all.map { it.name }
        assertTrue(names.distinct().size == names.size)
        assertTrue(DefaultClassificationRules.all.all { it.weight in 1..3 })
    }
}
