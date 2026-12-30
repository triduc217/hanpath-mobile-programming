package com.hust.hanpath.domain

import com.hust.hanpath.domain.stats.AchievementInput
import com.hust.hanpath.domain.stats.AchievementKind
import com.hust.hanpath.domain.stats.Achievements
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementsTest {

    private fun input(
        learned: Int = 0, streak: Int = 0, reviews: Int = 0, exams: Int = 0, perfect: Int = 0, bookmarks: Int = 0
    ) = AchievementInput(learned, streak, reviews, exams, perfect, bookmarks)

    @Test
    fun newUser_hasNothingEarned() {
        val list = Achievements.compute(input())
        assertEquals(AchievementKind.entries.size, list.size)
        assertTrue(list.none { it.earned })
    }

    @Test
    fun milestones_unlockAtTheirTarget() {
        val list = Achievements.compute(input(learned = 100, streak = 7, reviews = 499, exams = 1, perfect = 0, bookmarks = 10))
            .associateBy { it.kind }
        assertTrue(list.getValue(AchievementKind.FIRST_WORD).earned)
        assertTrue(list.getValue(AchievementKind.WORDS_100).earned)
        assertFalse(list.getValue(AchievementKind.WORDS_500).earned)
        assertTrue(list.getValue(AchievementKind.STREAK_3).earned)
        assertTrue(list.getValue(AchievementKind.STREAK_7).earned)
        assertFalse(list.getValue(AchievementKind.STREAK_30).earned)
        assertFalse(list.getValue(AchievementKind.REVIEWS_500).earned)
        assertTrue(list.getValue(AchievementKind.FIRST_EXAM).earned)
        assertFalse(list.getValue(AchievementKind.PERFECT_EXAM).earned)
        assertTrue(list.getValue(AchievementKind.BOOKMARKS_10).earned)
    }

    @Test
    fun progress_isCappedAtOne_andNextUpPicksTheClosest() {
        val list = Achievements.compute(input(learned = 900, streak = 2, reviews = 450))
        assertEquals(1f, list.first { it.kind == AchievementKind.WORDS_500 }.progress, 0f)
        // 450/500 = 0,9 là gần nhất (streak 2/3 ≈ 0,67).
        assertEquals(AchievementKind.REVIEWS_500, Achievements.nextUp(list)?.kind)
    }

    @Test
    fun nextUp_isNullWhenEverythingIsEarned() {
        val list = Achievements.compute(input(learned = 500, streak = 30, reviews = 500, exams = 3, perfect = 1, bookmarks = 12))
        assertTrue(list.all { it.earned })
        assertNull(Achievements.nextUp(list))
    }
}
