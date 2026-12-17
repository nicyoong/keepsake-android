package com.keepsake.server.domain.automation

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.NotFoundException
import java.time.Instant
import java.time.ZoneId
import java.util.UUID
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class AutomationRuleOpsTest {
    private val repo = FakeAutomationRepository()
    private val now = Instant.parse("2026-05-01T12:00:00Z").toEpochMilli()
    private val service = AutomationService(repo, clock = { now }, zone = { ZoneId.of("UTC") })
    private val account: UUID = UUID.fromString("00000000-0000-0000-0000-000000000001")

    @Test
    fun `rules can be created from templates enabled and deleted`() {
        val created = service.createRuleFromTemplate(account, "INVOICE_DUE")
        assertThat(created.accountId).isEqualTo(account.toString())
        assertThat(service.listRules(account)).hasSize(1)
        assertThat(service.setRuleEnabled(account, created.id, false).version).isEqualTo(2)
        assertThat(service.deleteRule(account, created.id)).isTrue()
        assertThatThrownBy { service.deleteRule(account, created.id) }.isInstanceOf(NotFoundException::class.java)
        assertThatThrownBy { service.createRuleFromTemplate(account, "UNKNOWN") }.isInstanceOf(BadRequestException::class.java)
        assertThatThrownBy { service.createRule(account, created.copy(actions = emptyList())) }.isInstanceOf(BadRequestException::class.java)
    }
}
