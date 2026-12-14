package com.shopsort.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ClassifyRequestDto(val text: String)

@Serializable
data class ExtractedFieldsDto(
    val price: Double? = null,
    val currency: String? = null,
    val brand: String? = null,
    val amount: String? = null,
)

@Serializable
data class AlternativeDto(
    val category: String,
    @SerialName("category_label") val categoryLabel: String,
    val confidence: Double,
)

@Serializable
data class ClassifyResponseDto(
    val status: String = "ok",
    val category: String? = null,
    @SerialName("category_label") val categoryLabel: String? = null,
    val confidence: Double? = null,
    val alternatives: List<AlternativeDto> = emptyList(),
    val keywords: List<String> = emptyList(),
    val explanation: String,
    val extracted: ExtractedFieldsDto = ExtractedFieldsDto(),
    val provider: String = "",
    @SerialName("is_fallback") val isFallback: Boolean = false,
    @SerialName("processing_ms") val processingMs: Int = 0,
)

@Serializable
data class CategoryDto(
    val code: String,
    val label: String,
    val examples: List<String> = emptyList(),
)

@Serializable
data class ErrorDto(
    @SerialName("error_code") val errorCode: String = "unknown",
    val message: String = "",
)
