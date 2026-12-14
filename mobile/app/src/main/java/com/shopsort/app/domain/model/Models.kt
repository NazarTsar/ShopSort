package com.shopsort.app.domain.model

/** Вхідні дані сценарію: текстовий опис товару. */
data class ProductInput(val text: String)

data class ExtractedFields(
    val price: Double?,
    val currency: String?,
    val brand: String?,
    val amount: String?,
)

/** Результат AI-класифікації у форматі, незалежному від JSON/HTTP. */
data class Classification(
    val category: String,
    val categoryLabel: String,
    val confidence: Double,
    val keywords: List<String>,
    val explanation: String,
    val extracted: ExtractedFields,
    val processingMs: Int,
)
