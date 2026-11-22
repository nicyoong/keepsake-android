package com.keepsake.domain.intelligence

import com.keepsake.core.model.Chunk
import com.keepsake.core.model.EntityKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationProductRecognizerTest {

    private fun recognize(text: String): List<RecognizedEntity> {
        val index = TextIndex.of(
            listOf(Chunk("d1:c0", "d1", 1, 1, null, text, 0, text.length, null, 1L)),
        )
        return LocationProductRecognizer().recognize(
            ExtractionContext("d1", index, DocumentCategory.INVOICE),
        )
    }

    @Test
    fun `an address label and a country are locations`() {
        val locations = recognize("Address: 12 Jalan Example, Kuala Lumpur\nIssued in Malaysia")
            .filter { it.kind == EntityKind.LOCATION }
        assertEquals(2, locations.size)
        assertTrue(locations.any { it.surface == "Malaysia" })
    }

    @Test
    fun `an explicit product label yields a product`() {
        val product = recognize("Product: Standing Desk").single()
        assertEquals(EntityKind.PRODUCT, product.kind)
        assertEquals("standing desk", product.normalizedName)
    }

    @Test
    fun `lines with prices are not guessed as products`() {
        assertTrue(recognize("Total: RM 10.00").isEmpty())
    }
}
