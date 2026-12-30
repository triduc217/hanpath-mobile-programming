package com.hust.hanpath.domain

import com.hust.hanpath.domain.curriculum.Curriculum
import com.hust.hanpath.domain.stats.StudyStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CurriculumAndStatsTest {

    @Test
    fun lessonCount_roundsUp() {
        assertEquals(34, Curriculum.lessonCount(506)) // HSK 1: 506 từ
        assertEquals(1, Curriculum.lessonCount(15))
        assertEquals(0, Curriculum.lessonCount(0))
    }

    @Test
    fun lessonRange_lastLessonIsShorter() {
        assertEquals(0 until 15, Curriculum.lessonRange(0, 506))
        assertEquals(495 until 506, Curriculum.lessonRange(33, 506))
    }

    @Test
    fun unitUnlock_needsEightyPercent() {
        assertTrue(Curriculum.isUnitUnlocked(1, emptyMap()))
        assertFalse(Curriculum.isUnitUnlocked(2, mapOf(1 to 0.79)))
        assertTrue(Curriculum.isUnitUnlocked(2, mapOf(1 to 0.8)))
    }

    @Test
    fun nextUnit_isFirstNotPassed() {
        assertEquals(1, Curriculum.nextUnit(emptyMap()))
        assertEquals(3, Curriculum.nextUnit(mapOf(1 to 1.0, 2 to 0.85, 3 to 0.5)))
        assertNull(Curriculum.nextUnit(Curriculum.UNITS.associateWith { 1.0 }))
    }

    @Test
    fun capOf_mapsUnitsToLevels() {
        assertEquals(1, Curriculum.capOf(4).level)
        assertEquals(2, Curriculum.capOf(5).level)
        assertEquals(3, Curriculum.capOf(9).level)
        assertEquals(9, Curriculum.UNIT_INFO.size)
    }

    @Test
    fun streak_countsConsecutiveDays() {
        val today = 20_000L
        assertEquals(3, StudyStats.streak(setOf(today, today - 1, today - 2, today - 5), today))
        // Hôm nay chưa học: vẫn giữ chuỗi tới hôm qua.
        assertEquals(2, StudyStats.streak(setOf(today - 1, today - 2), today))
        assertEquals(0, StudyStats.streak(setOf(today - 3), today))
    }

    @Test
    fun lastNDays_fillsMissingWithZero() {
        val days = StudyStats.lastNDays(mapOf(10L to 5, 8L to 2), today = 10L, n = 3)
        assertEquals(listOf(8L to 2, 9L to 0, 10L to 5), days)
    }

    @Test
    fun dayIndex_usesLocalOffset() {
        val sevenHours = 7 * 3_600_000
        // 1970-01-01 20:00 UTC = 1970-01-02 03:00 giờ Việt Nam.
        assertEquals(0L, StudyStats.dayIndex(20 * 3_600_000L, 0))
        assertEquals(1L, StudyStats.dayIndex(20 * 3_600_000L, sevenHours))
        assertEquals(4, StudyStats.dayOfWeek(0)) // 1/1/1970 là thứ Năm
        assertEquals(0, StudyStats.dayOfWeek(3)) // 4/1/1970 là Chủ nhật
    }
}
