package com.keepsake.server.api

import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.Runs
import java.sql.Connection
import java.sql.ResultSet
import java.sql.Statement
import javax.sql.DataSource
import org.junit.jupiter.api.Test
import org.springframework.test.web.servlet.get

class HealthControllerTest {

    private fun controller(databaseReady: Boolean): Any {
        val rows = mockk<ResultSet>()
        every { rows.next() } returns databaseReady
        every { rows.close() } just Runs
        val statement = mockk<Statement>()
        every { statement.queryTimeout = any() } just Runs
        every { statement.executeQuery("SELECT 1") } returns rows
        every { statement.close() } just Runs
        val connection = mockk<Connection>()
        every { connection.createStatement() } returns statement
        every { connection.close() } just Runs
        val dataSource = mockk<DataSource>()
        every { dataSource.connection } returns connection
        return HealthController(dataSource)
    }

    @Test
    fun liveIsPublicAndReturnsOk() {
        TestMvc.build(controller(true)).get("/api/v1/health/live").andExpect {
            status { isOk() }
            jsonPath("$.status") { value("ok") }
        }
    }

    @Test
    fun readyReturnsOkWhenTheDatabaseAnswers() {
        TestMvc.build(controller(true)).get("/api/v1/health/ready").andExpect {
            status { isOk() }
            jsonPath("$.status") { value("ok") }
        }
    }

    @Test
    fun readyReturnsServiceUnavailableWithoutDetailsWhenTheDatabaseFails() {
        TestMvc.build(controller(false)).get("/api/v1/health/ready").andExpect {
            status { isServiceUnavailable() }
            jsonPath("$.status") { value("unavailable") }
            jsonPath("$.detail") { doesNotExist() }
        }
    }
}
