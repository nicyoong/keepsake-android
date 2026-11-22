package com.keepsake.domain.intelligence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonOrgRulesTest {

    @Test
    fun `a legal suffix keeps the full organization name`() {
        val match = PersonOrgRules.orgSuffix.find("Provider: Example Insurance Berhad")!!
        assertEquals("Example Insurance Berhad", match.value)
    }

    @Test
    fun `person and organization labels are distinct`() {
        assertTrue(PersonOrgRules.personLabels.contains("policy holder"))
        assertTrue(PersonOrgRules.orgLabels.contains("provider"))
        assertTrue(PersonOrgRules.personLabels.none { it in PersonOrgRules.orgLabels })
    }
}
