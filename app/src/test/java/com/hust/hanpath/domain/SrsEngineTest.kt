package com.hust.hanpath.domain

import com.hust.hanpath.domain.srs.Grade
import com.hust.hanpath.domain.srs.Skill
import com.hust.hanpath.domain.srs.SrsEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kiểm thử thuật toán SM-2 theo cấu trúc Arrange – Act – Assert (Bài 5). */
class SrsEngineTest {
    private val now = 1_000_000_000_000L

    @Test
    fun firstReview_good_isDueTomorrow() {
        // Arrange: thẻ mới
        // Act
        val card = SrsEngine.review(null, "1-0001", Skill.READ, Grade.GOOD, now)
        // Assert
        assertEquals(1, card.intervalDays)
        assertEquals(1, card.reps)
        assertEquals(now + SrsEngine.DAY_MS, card.due)
        assertEquals("1-0001:read", card.id)
    }

    @Test
    fun firstReview_easy_jumpsThreeDays() {
        val card = SrsEngine.review(null, "w", Skill.LISTEN, Grade.EASY, now)
        assertEquals(3, card.intervalDays)
        assertEquals(2.65, card.ease, 1e-9)
    }

    @Test
    fun secondReview_hardGivesThree_goodGivesSix() {
        val first = SrsEngine.review(null, "w", Skill.READ, Grade.GOOD, now)
        assertEquals(3, SrsEngine.review(first, "w", Skill.READ, Grade.HARD, now).intervalDays)
        assertEquals(6, SrsEngine.review(first, "w", Skill.READ, Grade.GOOD, now).intervalDays)
    }

    @Test
    fun thirdReview_multipliesByEase() {
        var c = SrsEngine.review(null, "w", Skill.READ, Grade.GOOD, now)
        c = SrsEngine.review(c, "w", Skill.READ, Grade.GOOD, now)
        c = SrsEngine.review(c, "w", Skill.READ, Grade.GOOD, now)
        assertEquals(15, c.intervalDays) // round(6 * 2.5)
    }

    @Test
    fun wrongAnswer_resetsAndComesBackInTenMinutes() {
        var c = SrsEngine.review(null, "w", Skill.WRITE, Grade.GOOD, now)
        c = SrsEngine.review(c, "w", Skill.WRITE, Grade.AGAIN, now)
        assertEquals(0, c.reps)
        assertEquals(1, c.lapses)
        assertEquals(0, c.intervalDays)
        assertEquals(now + SrsEngine.RELEARN_MS, c.due)
        assertEquals(2.3, c.ease, 1e-9)
    }

    @Test
    fun ease_neverDropsBelowMinimum() {
        var c = SrsEngine.review(null, "w", Skill.SPEAK, Grade.AGAIN, now)
        repeat(20) { c = SrsEngine.review(c, "w", Skill.SPEAK, Grade.AGAIN, now) }
        assertTrue(c.ease >= SrsEngine.MIN_EASE)
        assertEquals(SrsEngine.MIN_EASE, c.ease, 1e-9)
    }

    @Test
    fun skill_fromKey_fallsBackToRead() {
        assertEquals(Skill.LISTEN, Skill.fromKey("listen"))
        assertEquals(Skill.READ, Skill.fromKey("unknown"))
    }
}
