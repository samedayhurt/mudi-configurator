package com.glinet.configurator.core.result

/**
 * A sealed class that represents the result of an asynchronous operation.
 *
 * This class provides three possible states:
 * - [Success]: The operation completed successfully with a result of type [T]
 * - [Error]: The operation failed with a [Throwable]
 * - [Loading]: The operation is in progress
 *
 * @param T The type of data returned on success
 */
sealed class Result<out T> {
    /**
     * Represents a successful operation with result data.
     *
     * @param T The type of data returned
     * @param data The successful result data
     */
    data class Success<T>(val data: T) : Result<T>()

    /**
     * Represents a failed operation.
     *
     * @param exception The throwable exception that caused the failure
     */
    data class Error(val exception: Throwable) : Result<Nothing>()

    /**
     * Represents an operation that is currently in progress.
     */
    object Loading : Result<Nothing>()

    /**
     * Returns the successful data or null if this is not a [Success] result.
     */
    fun getOrNull(): T? = when (this) {
        is Success -> data
        else -> null
    }

    /**
     * Returns the exception or null if this is not an [Error] result.
     */
    fun exceptionOrNull(): Throwable? = when (this) {
        is Error -> exception
        else -> null
    }

    /**
     * Returns true if this is a [Loading] result.
     */
    fun isLoading(): Boolean = this is Loading

    /**
     * Returns true if this is a [Success] result.
     */
    fun isSuccess(): Boolean = this is Success

    /**
     * Returns true if this is an [Error] result.
     */
    fun isError(): Boolean = this is Error

    /**
     * Applies the given [block] if this is a [Success] result.
     */
    inline fun <R> map(block: (T) -> R): Result<R> = when (this) {
        is Success -> Success(block(data))
        is Error -> Error(exception)
        is Loading -> Loading
    }

    /**
     * Applies the given [block] if this is an [Error] result.
     */
    inline fun onError(block: (Throwable) -> Unit): Result<T> {
        if (this is Error) {
            block(exception)
        }
        return this
    }

    /**
     * Applies the given [block] if this is a [Success] result.
     */
    inline fun onSuccess(block: (T) -> Unit): Result<T> {
        if (this is Success) {
            block(data)
        }
        return this
    }

    /**
     * Applies the given [block] if this is a [Loading] result.
     */
    inline fun onLoading(block: () -> Unit): Result<T> {
        if (this is Loading) {
            block()
        }
        return this
    }
}
