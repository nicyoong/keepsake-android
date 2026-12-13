package com.keepsake.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class EntityKindTest {

    @Test
    fun `entity kinds cover people, organizations, products and events`() {
        assertEquals(
            listOf(
                "PERSON", "ORG", "DATE", "AMOUNT", "LOCATION", "PRODUCT", "EVENT",
                "ASSET", "FINANCIAL_ACCOUNT", "CUSTOM", "GENERIC",
            ),
            EntityKind.entries.map { it.name },
        )
    }
}
