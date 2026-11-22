package com.keepsake.domain.intelligence

import org.junit.Assert.assertTrue
import org.junit.Test

class ValidationReportTest {

    @Test
    fun `a report can carry fields without issues`() {
        assertTrue(ValidationReport(emptyList()).issues.isEmpty())
    }
}
