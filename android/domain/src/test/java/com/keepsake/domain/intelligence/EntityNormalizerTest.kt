package com.keepsake.domain.intelligence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class EntityNormalizerTest {

    @Test
    fun `case and spacing are normalized without dropping words`() {
        assertEquals("example design studio", EntityNormalizer.normalize("  Example   Design Studio. "))
        assertEquals("northwind supply sdn bhd", EntityNormalizer.normalize("Northwind Supply Sdn Bhd"))
    }

    @Test
    fun `similar but different names stay distinct`() {
        assertNotEquals(
            EntityNormalizer.normalize("Example Design"),
            EntityNormalizer.normalize("Example Design Studio"),
        )
    }
}
