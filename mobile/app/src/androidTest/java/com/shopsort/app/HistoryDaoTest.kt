package com.shopsort.app

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shopsort.app.data.local.AppDatabase
import com.shopsort.app.data.local.HistoryEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Інструментальний тест Room (запуск: gradlew connectedDebugAndroidTest на емуляторі/телефоні). */
@RunWith(AndroidJUnit4::class)
class HistoryDaoTest {
    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            AppDatabase::class.java,
        ).build()
    }

    @After
    fun tearDown() = db.close()

    private fun entity(text: String, at: Long) = HistoryEntity(
        createdAt = at, inputText = text, category = "electronics", categoryLabel = "Електроніка",
        confidence = 0.9, explanation = "", keywords = "", price = null, currency = null, brand = null, amount = null,
    )

    @Test
    fun insertOrderAndDelete() = runTest {
        val dao = db.historyDao()
        val first = dao.insert(entity("перший", 1))
        dao.insert(entity("другий", 2))
        assertEquals(listOf("другий", "перший"), dao.observeAll().first().map { it.inputText })
        dao.deleteById(first)
        assertNull(dao.getById(first))
        dao.clear()
        assertEquals(0, dao.observeAll().first().size)
    }
}
