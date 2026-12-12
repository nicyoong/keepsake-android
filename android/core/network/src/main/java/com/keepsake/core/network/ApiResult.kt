package com.keepsake.core.network

import java.io.IOException
import java.net.SocketTimeoutException
import kotlinx.serialization.json.Json
import retrofit2.HttpException

/** The outcome of one remote call. No exception reaches a ViewModel. */
sealed interface ApiResult<out T> {
    data class Success<T>(val value: T) : ApiResult<T>

    data class HttpError(
        val status: Int,
        val code: String,
        val message: String,
        val fieldErrors: List<FieldErrorDto> = emptyList(),
        val correlationId: String? = null,
    ) : ApiResult<Nothing>

    /** The server could not be reached. Local features keep working. */
    data class ConnectionError(val reason: String) : ApiResult<Nothing>
}

/**
 * Runs a Retrofit call and maps every failure to [ApiResult]. The error body is parsed
 * when the server sent one; otherwise a stable generic message is used.
 */
class ApiCaller(
    private val json: Json = Json { ignoreUnknownKeys = true; isLenient = true },
) {

    suspend fun <T> call(block: suspend () -> T): ApiResult<T> =
        try {
            ApiResult.Success(block())
        } catch (ex: HttpException) {
            val body = runCatching { ex.response()?.errorBody()?.string() }.getOrNull()
            val parsed = body?.let { runCatching { json.decodeFromString<ApiErrorDto>(it) }.getOrNull() }
            ApiResult.HttpError(
                status = ex.code(),
                code = parsed?.code ?: "HTTP_${ex.code()}",
                message = parsed?.message ?: "The server rejected the request",
                fieldErrors = parsed?.fieldErrors ?: emptyList(),
                correlationId = parsed?.correlationId,
            )
        } catch (ex: SocketTimeoutException) {
            ApiResult.ConnectionError("timeout")
        } catch (ex: IOException) {
            ApiResult.ConnectionError("offline")
        } catch (ex: Exception) {
            ApiResult.ConnectionError("unexpected")
        }
}
