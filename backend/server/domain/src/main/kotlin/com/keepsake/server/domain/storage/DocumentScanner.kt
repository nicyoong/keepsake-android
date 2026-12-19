package com.keepsake.server.domain.storage
import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.ServiceUnavailableException
import java.io.InputStream
import java.net.Socket
/** Scans a completed plain document before it becomes available. */
interface DocumentScanner {
    fun requireClean(content: InputStream)
}
object NoopDocumentScanner : DocumentScanner {
    override fun requireClean(content: InputStream) = Unit
}
/** ClamAV daemon INSTREAM client. It fails closed when the scan cannot finish. */
class ClamAvTcpScanner(private val host: String, private val port: Int, private val timeoutMillis: Int = 5000) : DocumentScanner {
    override fun requireClean(content: InputStream) {
        try {
            Socket(host, port).use { socket ->
                socket.soTimeout = timeoutMillis
                val out = socket.getOutputStream()
                out.write("zINSTREAM\u0000".toByteArray(Charsets.US_ASCII))
                val buffer = ByteArray(8192)
                while (true) {
                    val read = content.read(buffer)
                    if (read < 0) break
                    if (read == 0) continue
                    out.write(byteArrayOf((read ushr 24).toByte(), (read ushr 16).toByte(), (read ushr 8).toByte(), read.toByte()))
                    out.write(buffer, 0, read)
                }
                out.write(byteArrayOf(0, 0, 0, 0))
                out.flush()
                val reply = socket.getInputStream().readBytes().toString(Charsets.UTF_8)
                    .trimEnd('\u0000', '\r', '\n', ' ')
                if (reply.contains("FOUND")) throw BadRequestException("MALWARE_DETECTED", "The file was rejected by the malware scan")
                if (!reply.endsWith("OK")) throw ServiceUnavailableException("SCANNER_UNAVAILABLE", "Document scan is not available")
            }
        } catch (failure: BadRequestException) {
            throw failure
        } catch (failure: ServiceUnavailableException) {
            throw failure
        } catch (failure: Exception) {
            throw ServiceUnavailableException("SCANNER_UNAVAILABLE", "Document scan is not available")
        }
    }
}
