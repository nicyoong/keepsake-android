package com.keepsake.server.app
import com.fasterxml.jackson.databind.ObjectMapper
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import org.springframework.boot.builder.SpringApplicationBuilder
import org.springframework.context.ConfigurableApplicationContext
class BackupRestoreIntegrationTest {
    private val mapper = ObjectMapper()
    private val http = HttpClient.newHttpClient()

    private fun send(method: String, url: String, body: String? = null, token: String? = null): HttpResponse<ByteArray> {
        val builder = HttpRequest.newBuilder(URI.create(url)).method("$method",
            body?.let { HttpRequest.BodyPublishers.ofString(it) } ?: HttpRequest.BodyPublishers.noBody())
        builder.header("Content-Type", "application/json")
        if (token != null) builder.header("Authorization", "Bearer $token")
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofByteArray())
    }

    private fun start(pg: EmbeddedPostgres, storage: Path): ConfigurableApplicationContext =
        SpringApplicationBuilder(KeepsakeServerApplication::class.java).run("--server.port=0",
            "--spring.datasource.url=${pg.getJdbcUrl("postgres", "postgres")}", "--spring.datasource.username=postgres",
            "--spring.datasource.password=postgres", "--spring.datasource.driver-class-name=org.postgresql.Driver",
            "--keepsake.storage.root=$storage", "--keepsake.storage.part-size=1048576",
            "--keepsake.storage.encryption-key=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
            "--keepsake.security.max-auth-attempts-per-minute=1000", "--spring.main.banner-mode=off")

    private fun base(app: ConfigurableApplicationContext) = "http://localhost:${app.environment.getProperty("local.server.port")}"

    private fun tool(name: String): String {
        val dir = System.getProperty("keepsake.pgBin")?.takeIf { it.isNotBlank() }
        val exe = if (System.getProperty("os.name").startsWith("Windows")) "$name.exe" else name
        val command = if (dir != null) Path.of(dir, exe).toString() else name
        assumeTrue(runCatching { ProcessBuilder(command, "--version").start().waitFor() == 0 }.getOrDefault(false),
            "$name is required")
        return command
    }

    private fun run(tool: String, vararg args: String) {
        val process = ProcessBuilder(listOf(tool) + args).redirectErrorStream(true)
            .apply { environment()["PGPASSWORD"] = "postgres" }.start()
        val output = process.inputStream.bufferedReader().readText()
        assertEquals(0, process.waitFor(), "$tool failed: $output")
    }

    private fun sha256(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
    @Test
    fun backupAndRestoreRestoresAccountAndDocument() {
        val pgDump = tool("pg_dump")
        val pgRestore = tool("pg_restore")
        val root = Files.createTempDirectory("keepsake-backup-test")
        val storage = Files.createDirectories(root.resolve("storage"))
        val pg1 = EmbeddedPostgres.builder().start()
        val pg2 = EmbeddedPostgres.builder().start()
        val app1 = start(pg1, storage)
        try {
            val base = base(app1)
            val registered = send("POST", "$base/api/v1/auth/register",
                """{"email":"restore-owner@example.com","password":"correct horse 42","displayName":"Test"}""")
            assertEquals(201, registered.statusCode(), String(registered.body()))
            val token = mapper.readTree(registered.body())["accessToken"].asText()
            val created = send("POST", "$base/api/v1/documents",
                """{"title":"Backup lease","originalFilename":"lease.pdf","mimeType":"application/pdf","documentType":"PDF"}""", token)
            assertEquals(201, created.statusCode(), String(created.body()))
            val documentId = mapper.readTree(created.body())["id"].asText()
            app1.close()

            val dump = root.resolve("keepsake.dump")
            run(pgDump, "--format=custom", "--no-owner", "--file=$dump", "--host=localhost", "--port=${pg1.port}",
                "--dbname=postgres", "--username=postgres")
            val dumpCopy = root.resolve("keepsake.dump.copy")
            Files.copy(dump, dumpCopy)
            assertEquals(sha256(Files.readAllBytes(dump)), sha256(Files.readAllBytes(dumpCopy)))
            run(pgRestore, "--no-owner", "--clean", "--if-exists", "--host=localhost", "--port=${pg2.port}",
                "--dbname=postgres", "--username=postgres", dumpCopy.toString())

            val app2 = start(pg2, root.resolve("restored-storage"))
            try {
                val restoredBase = base(app2)
                val login = send("POST", "$restoredBase/api/v1/auth/login",
                    """{"email":"restore-owner@example.com","password":"correct horse 42"}""")
                assertEquals(200, login.statusCode(), String(login.body()))
                val restoredToken = mapper.readTree(login.body())["accessToken"].asText()
                val document = send("GET", "$restoredBase/api/v1/documents/$documentId", null, restoredToken)
                assertEquals(200, document.statusCode(), String(document.body()))
                assertEquals("Backup lease", mapper.readTree(document.body())["title"].asText())
            } finally { app2.close() }
        } finally { if (app1.isActive) app1.close(); runCatching { pg1.close() }; runCatching { pg2.close() } }
    }
}
