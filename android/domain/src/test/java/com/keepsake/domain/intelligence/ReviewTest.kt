package com.keepsake.domain.intelligence

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewTest {

    @Test
    fun `machine output is not a user review`() {
        assertFalse(ReviewStatus.MACHINE.isUserSet)
        assertTrue(ReviewStatus.CONFIRMED.isUserSet)
        assertTrue(ReviewStatus.EDITED.isUserSet)
        assertTrue(ReviewStatus.REJECTED.isUserSet)
        assertTrue(ReviewStatus.UNCERTAIN.isUserSet)
    }

    @Test
    fun `extraction methods keep their meaning`() {
        assertTrue(ExtractionMethod.entries.contains(ExtractionMethod.PROVIDER))
        assertTrue(IssueSeverity.entries.contains(IssueSeverity.REVIEW))
    }
}
