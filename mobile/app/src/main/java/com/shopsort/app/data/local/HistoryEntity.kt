package com.shopsort.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Локальний запис історії. Зберігається ЛИШЕ успішний результат (status = "done"):
 * помилки мережі/сервера та невалідні відповіді в базу не потрапляють.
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
) {
    companion object {
        const val STATUS_DONE = "done"
    }
}
