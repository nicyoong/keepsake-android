package com.keepsake.core.common

/**
 * A minimal, JVM-safe result type. Use this instead of [android.util.Result].
 *
 * [Success] wraps a non-null value; [Failure] wraps a [Throwable].
 */
sealed interface Result<out T> {
    data class Success<out T>(val value: T) : Result<T>
    data class Failure(val error: Throwable) : Result<Nothing>

    val isSuccess: Boolean
        get() = this is Success

    inline fun <R> map(transform: (T) -> R): Result<R> =
        when (this) {
            is Success -> Success(transform(value))
            is Failure -> this
        }

    inline fun getOrNull(): T? = (this as? Success)?.value
    inline fun getOrDefault(default: T): T = (this as? Success)?.value ?: default

    companion object {
        fun <T> of(block: () -> T): Result<T> =
            try {
                Success(block())
            } catch (t: Throwable) {
                Failure(t)
            }
    }
}
