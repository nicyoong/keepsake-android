package com.keepsake.core.database
import com.keepsake.domain.assistant.EvidenceSourceType
import com.keepsake.domain.intelligence.DocumentCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
class AssistantEvidenceMapperTest {
    @Test
    fun `confirmed fields stay distinct from machine fields and carry real source pointers`() {
        val row = FieldRow("f1", "d1", "Policy A", 2, 1_700_000_000_000L, "INSURANCE", "expiration_date",
            "Expiration date", "2026-06-30", "2026-06-30", null, "HIGH", "CONFIRMED", 2, "c1", "Expires on 2026-06-30")
        val item = AssistantEvidenceMapper.field(row)
        assertEquals("field:f1", item.id)
        assertEquals(EvidenceSourceType.USER_CONFIRMED, item.sourceType)
        assertEquals(DocumentCategory.INSURANCE, item.category)
        assertEquals("2026-06-30", item.date.toString())
        assertTrue(item.verified)
        val machine = AssistantEvidenceMapper.field(row.copy(status = "MACHINE", currency = "usd"))
        assertEquals(EvidenceSourceType.MACHINE_EXTRACTED, machine.sourceType)
        assertEquals(null, machine.currency)
        val document = AssistantEvidenceMapper.document(DocumentRow("d1", "Policy A", null, 2, 1L, "INSURANCE"))
        assertEquals("document:d1", document.id)
        assertEquals("Policy A", document.snippet)
    }
}
