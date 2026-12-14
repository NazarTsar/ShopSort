package com.shopsort.app.domain.model

/** Вхідні дані сценарію: текстовий опис товару. */
data class ProductInput(val text: String)

data class ExtractedFields(
    val price: Double?,
    val currency: String?,
    val brand: String?,
    val amount: String?,
)

/** Лаба 6: статус результату AI. */
enum class ResultStatus(val code: String) {
    CONFIDENT("ok"),
    UNCERTAIN("uncertain"),
    NO_RESULT("no_result");

    companion object {
        fun fromCode(code: String): ResultStatus? = entries.find { it.code == code }
    }
}

data class Alternative(val category: String, val categoryLabel: String, val confidence: Double)

/** Результат AI-класифікації у форматі, незалежному від JSON/HTTP. */
data class Classification(
    val category: String,
    val categoryLabel: String,
    val confidence: Double,
    val keywords: List<String>,
    val explanation: String,
    val extracted: ExtractedFields,
    val processingMs: Int,
    val status: ResultStatus = ResultStatus.CONFIDENT,
    val alternatives: List<Alternative> = emptyList(),
    val isFallback: Boolean = false,
    /** Категорія, яку користувач обрав сам серед альтернатив (null - не обирав). */
    val userChoice: Alternative? = null,
) {
    /** Категорія для показу: вибір користувача має пріоритет над моделлю. */
    val displayLabel: String get() = userChoice?.categoryLabel ?: categoryLabel
}
