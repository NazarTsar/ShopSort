package com.shopsort.app.domain.model

/** Збережений історичний результат: показується як є, без повторного запуску AI. */
data class HistoryRecord(
    val id: Long,
    val createdAt: Long,
    val inputText: String,
    val result: Classification,
) {
    /** Коротке представлення вхідних даних для списку. */
    val inputSummary: String
        get() = if (inputText.length <= 60) inputText else inputText.take(57) + "…"
}
