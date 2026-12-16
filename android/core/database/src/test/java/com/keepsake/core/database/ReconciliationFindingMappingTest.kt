package com.keepsake.core.database

import com.keepsake.domain.intelligence.FieldNames
import com.keepsake.domain.intelligence.FieldReference
import com.keepsake.domain.intelligence.IssueSeverity
import com.keepsake.domain.intelligence.ReconciliationFinding
import com.keepsake.domain.intelligence.ReconciliationKind
import org.junit.Assert.assertEquals
import org.junit.Test

class ReconciliationFindingMappingTest {

    private val finding = ReconciliationFinding(
        ReconciliationKind.CONFLICTING_DATE,
        IssueSeverity.REVIEW,
        FieldNames.EXPIRATION_DATE,
        "Expiration date differs: 2027-01-31 and 2027-02-28",
        FieldReference("a", "a:f", FieldNames.EXPIRATION_DATE, "Expiration date", "2027-01-31"),
        FieldReference("b", "b:f", FieldNames.EXPIRATION_DATE, "Expiration date", "2027-02-28"),
    )

    @Test
    fun `a row keeps both values and returns the same finding`() {
        val row = finding.toEntity(5L)
        assertEquals(5L, row.createdAt)
        assertEquals("a:f", row.leftFieldId)
        val back = row.toDomain()
        assertEquals(finding.id, back.id)
        assertEquals(finding.message, back.message)
        assertEquals("Expiration date", back.left.label)
        assertEquals(IssueSeverity.REVIEW, back.severity)
    }

    @Test
    fun `a shared identifier is information, a conflict needs review`() {
        val shared = finding.toEntity(0L).copy(kind = ReconciliationKind.SHARED_IDENTIFIER.name)
        assertEquals(IssueSeverity.INFO, shared.toDomain().severity)
        assertEquals(IssueSeverity.REVIEW, finding.toEntity(0L).toDomain().severity)
    }
}
