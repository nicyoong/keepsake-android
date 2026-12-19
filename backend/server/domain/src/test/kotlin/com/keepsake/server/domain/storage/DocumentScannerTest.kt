package com.keepsake.server.domain.storage

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.ServiceUnavailableException
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.net.ServerSocket
import kotlin.concurrent.thread
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class DocumentScannerTest {
    private fun serve(expected: ByteArray, reply: String, action: (Int) -> Unit) {
        val server = ServerSocket(0)
        val worker = thread {
            server.accept().use { socket ->
                val input = socket.getInputStream()
                val command = buildString { while (true) { val b = input.read(); if (b <= 0) break; append(b.toChar()) } }
                assertEquals("zINSTREAM", command)
                val data = DataInputStream(input)
                val received = ByteArrayOutputStream()
                var size = data.readInt()
                while (size > 0) { received.write(data.readNBytes(size)); size = data.readInt() }
                assertArrayEquals(expected, received.toByteArray())
                socket.getOutputStream().write(reply.toByteArray())
                socket.getOutputStream().flush()
            }
        }
        try { action(server.localPort) } finally { worker.join(2000); server.close() }
    }

    @Test
    fun cleanReplyPassesAndInfectedReplyIsRejected() {
        val content = "synthetic pdf".toByteArray()
        serve(content, "stream: OK\u0000") { port ->
            ClamAvTcpScanner("127.0.0.1", port, 2000).requireClean(content.inputStream())
        }
        serve(content, "stream: Eicar-Test FOUND\u0000") { port ->
            val failure = assertThrows(BadRequestException::class.java) {
                ClamAvTcpScanner("127.0.0.1", port, 2000).requireClean(content.inputStream())
            }
            assertEquals("MALWARE_DETECTED", failure.code)
        }
    }

    @Test
    fun anUnavailableScannerFailsClosed() {
        val closed = ServerSocket(0)
        val port = closed.localPort
        closed.close()
        assertThrows(ServiceUnavailableException::class.java) {
            ClamAvTcpScanner("127.0.0.1", port, 500).requireClean("data".toByteArray().inputStream())
        }
    }
}
