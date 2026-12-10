package com.autometric.app.domain.util

/**
 * Единая обёртка результата асинхронных операций (сеть / локальный кэш).
 */
sealed interface AppResult<out T> {
    data object Loading : AppResult<Nothing>

    data class Success<T>(
        val data: T,
        val isFromCache: Boolean = false
    ) : AppResult<T>

    data class Error(
        val message: String,
        val throwable: Throwable? = null
    ) : AppResult<Nothing>
}
