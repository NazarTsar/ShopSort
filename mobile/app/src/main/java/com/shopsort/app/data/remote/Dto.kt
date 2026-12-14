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
data class ClassifyResponseDto(
    val category: String,
    @SerialName("category_label") val categoryLabel: String,
    val confidence: Double,
    val keywords: List<String> = emptyList(),
    val explanation: String,
    val extracted: ExtractedFieldsDto = ExtractedFieldsDto(),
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
