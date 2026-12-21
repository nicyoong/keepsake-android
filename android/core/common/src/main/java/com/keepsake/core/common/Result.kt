package com.keepsake.core.common

/**
 * A minimal, JVM-safe result type. Use this instead of [android.util.Result].
 *
 * [Success] wraps a non-null value; [Failure] wraps a [Throwable].
 */
sealed class Result<out T> {
    data class Success<T>(val value: T) : Result<T>()
    data class Failure(val error: Throwable) : Result<Nothing>()

    val isSuccess: Boolean
        get() = this is Success

    fun <R> map(transform: (T) -> R): Result<R> =
        when (this) {
            is Success -> Success(transform(value))
            is Failure -> this
        }

    fun getOrNull(): T? = (this as? Success)?.value

    fun getOrDefault(default: @UnsafeVariance T): T =
        when (this) {
            is Success -> value
            is Failure -> default
        }

    companion object {
        fun <T> of(block: () -> T): Result<T> {
            return try {
                Success(block())
            } catch (t: Throwable) {
                Failure(t)
            }
        }
    }
}
