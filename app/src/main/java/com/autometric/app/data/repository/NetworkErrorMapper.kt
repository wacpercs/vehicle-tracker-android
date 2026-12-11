package com.autometric.app.data.repository

import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

internal fun Throwable.toReadableNetworkMessage(): String = when (this) {
    is UnknownHostException -> "Нет подключения к интернету. Проверьте сеть."
    is SocketTimeoutException -> "Сервер NHTSA отвечает слишком долго (таймаут). Повторите запрос или введите данные вручную."
    is IOException -> "Ошибка сети при обращении к API."
    is HttpException -> "Сервер вернул ошибку (${code()}). Попробуйте позже."
    is SerializationException -> "Не удалось разобрать ответ от сервера."
    else -> localizedMessage ?: "Неизвестная ошибка при загрузке данных."
}
