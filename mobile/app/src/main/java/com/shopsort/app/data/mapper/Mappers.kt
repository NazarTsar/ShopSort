package com.shopsort.app.data.mapper

import com.shopsort.app.data.remote.ClassifyResponseDto
import com.shopsort.app.data.remote.ErrorDto
import com.shopsort.app.data.remote.NetworkModule
import com.shopsort.app.domain.model.Alternative
import com.shopsort.app.domain.model.AppError
import com.shopsort.app.domain.model.Classification
import com.shopsort.app.domain.model.ExtractedFields
import com.shopsort.app.domain.model.ResultStatus
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.io.InterruptedIOException

/** DTO -> доменна модель з перевіркою узгодженості відповіді (некоректна -> SerializationException). */
fun ClassifyResponseDto.toDomain(): Classification {
    val resultStatus = ResultStatus.fromCode(status) ?: throw SerializationException("Unknown status $status")
    val alternatives = alternatives.map {
        if (it.confidence !in 0.0..1.0) throw SerializationException("Invalid alternative")
        Alternative(it.category, it.categoryLabel, it.confidence)
    }
    val extractedFields = ExtractedFields(extracted.price, extracted.currency, extracted.brand, extracted.amount)
    if (resultStatus == ResultStatus.NO_RESULT) {
        return Classification(
            category = "", categoryLabel = "", confidence = 0.0, keywords = emptyList(),
            explanation = explanation, extracted = extractedFields, processingMs = processingMs,
            status = resultStatus, isFallback = isFallback,
        )
    }
    val cat = category
    val label = categoryLabel
    val conf = confidence
    if (cat.isNullOrBlank() || label.isNullOrBlank() || conf == null || conf !in 0.0..1.0) {
        throw SerializationException("Invalid classification payload")
    }
    if (resultStatus == ResultStatus.UNCERTAIN && alternatives.isEmpty()) {
        throw SerializationException("Uncertain result without alternatives")
    }
    return Classification(
        category = cat,
        categoryLabel = label,
        confidence = conf,
        keywords = keywords,
        explanation = explanation,
        extracted = extractedFields,
        processingMs = processingMs,
        status = resultStatus,
        alternatives = alternatives,
        isFallback = isFallback,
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
