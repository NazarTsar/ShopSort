package com.shopsort.app.data.mapper

import com.shopsort.app.data.remote.ClassifyResponseDto
import com.shopsort.app.data.remote.ErrorDto
import com.shopsort.app.data.remote.NetworkModule
import com.shopsort.app.domain.model.AppError
import com.shopsort.app.domain.model.Classification
import com.shopsort.app.domain.model.ExtractedFields
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.io.InterruptedIOException

fun ClassifyResponseDto.toDomain(): Classification {
    if (category.isBlank() || confidence !in 0.0..1.0) throw SerializationException("Invalid classification payload")
    return Classification(
        category = category,
        categoryLabel = categoryLabel,
        confidence = confidence,
        keywords = keywords,
        explanation = explanation,
        extracted = ExtractedFields(extracted.price, extracted.currency, extracted.brand, extracted.amount),
        processingMs = processingMs,
    )
}

/** Перетворює технічний виняток на категорію помилки для UI. */
fun Throwable.toAppError(): AppError = when (this) {
    is InterruptedIOException -> AppError.Timeout // SocketTimeoutException теж сюди
    is IOException -> AppError.Network
    is SerializationException, is IllegalArgumentException -> AppError.InvalidResponse
    is HttpException -> {
        val body = response()?.errorBody()?.string()
        val message = body?.let {
            runCatching { NetworkModule.json.decodeFromString(ErrorDto.serializer(), it).message }.getOrNull()
        }?.takeIf { it.isNotBlank() }
        when (code()) {
            in 400..499 -> AppError.InvalidInput(message ?: "Сервер відхилив запит (${code()}).")
            else -> AppError.Server(message ?: "Помилка сервера (${code()}). Спробуйте пізніше.")
        }
    }
    else -> AppError.Unknown
}
