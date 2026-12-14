package com.shopsort.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Локальний запис історії. Зберігається лише придатний результат (впевнений або невпевнений з альтернативами):
 * помилки мережі/сервера, невалідні відповіді та "немає результату" в базу не потрапляють.
 *
 * v2 (лаба 6): result_status, alternatives, user_category, user_category_label, is_fallback.
 */
@Entity(tableName = "history", indices = [Index("created_at")])
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "input_text") val inputText: String,
    @ColumnInfo(name = "category") val category: String,
    @ColumnInfo(name = "category_label") val categoryLabel: String,
    @ColumnInfo(name = "confidence") val confidence: Double,
    @ColumnInfo(name = "explanation") val explanation: String,
    @ColumnInfo(name = "keywords") val keywords: String,
    @ColumnInfo(name = "price") val price: Double?,
    @ColumnInfo(name = "currency") val currency: String?,
    @ColumnInfo(name = "brand") val brand: String?,
    @ColumnInfo(name = "amount") val amount: String?,
    @ColumnInfo(name = "status") val status: String = STATUS_DONE,
    @ColumnInfo(name = "result_status", defaultValue = "ok") val resultStatus: String = "ok",
    @ColumnInfo(name = "alternatives", defaultValue = "") val alternatives: String = "",
    @ColumnInfo(name = "user_category") val userCategory: String? = null,
    @ColumnInfo(name = "user_category_label") val userCategoryLabel: String? = null,
    @ColumnInfo(name = "is_fallback", defaultValue = "0") val isFallback: Boolean = false,
) {
    companion object {
        const val STATUS_DONE = "done"
    }
}
