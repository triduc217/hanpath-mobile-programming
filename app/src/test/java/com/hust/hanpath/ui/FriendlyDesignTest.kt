package com.hust.hanpath.ui

import com.hust.hanpath.domain.stats.StudyStats
import com.hust.hanpath.ui.components.starsFor
import com.hust.hanpath.ui.today.PartOfDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** Kiểm thử phần logic của giao diện mới: lời chào theo buổi, từ của hôm nay, số sao ở màn kết quả. */
class FriendlyDesignTest {

    @Test
    fun partOfDay_coversEveryHour() {
        assertEquals(PartOfDay.NIGHT, PartOfDay.of(4))
        assertEquals(PartOfDay.MORNING, PartOfDay.of(5))
        assertEquals(PartOfDay.MORNING, PartOfDay.of(10))
        assertEquals(PartOfDay.NOON, PartOfDay.of(12))
        assertEquals(PartOfDay.AFTERNOON, PartOfDay.of(17))
        assertEquals(PartOfDay.EVENING, PartOfDay.of(18))
        assertEquals(PartOfDay.NIGHT, PartOfDay.of(23))
    }

    @Test
    fun wordOfDay_isStableWithinADayAndChangesNextDay() {
        val size = 500
        val today = StudyStats.wordOfDayIndex(20_000, size)
        assertEquals(today, StudyStats.wordOfDayIndex(20_000, size))
        assertNotEquals(today, StudyStats.wordOfDayIndex(20_001, size))
        // Luôn nằm trong danh sách, kể cả ngày âm hoặc danh sách rỗng.
        assertEquals(true, StudyStats.wordOfDayIndex(-3, size) in 0 until size)
        assertEquals(0, StudyStats.wordOfDayIndex(5, 0))
    }

    @Test
    fun stars_followTheScore() {
        assertEquals(0, starsFor(4, 10))
        assertEquals(1, starsFor(5, 10))
        assertEquals(2, starsFor(8, 10))   // mức đạt 80% = 2 sao
        assertEquals(3, starsFor(10, 10))
        assertEquals(0, starsFor(0, 0))
    }
}
