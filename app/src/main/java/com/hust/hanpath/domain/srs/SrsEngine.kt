package com.hust.hanpath.domain.srs

import kotlin.math.max
import kotlin.math.roundToInt

/** Bốn kỹ năng được ôn riêng cho từng từ (giống bản web: lib/types.ts). */
enum class Skill(val key: String) {
    READ("read"),
    LISTEN("listen"),
    WRITE("write"),
    SPEAK("speak");

    companion object {
        fun fromKey(key: String): Skill = entries.firstOrNull { it.key == key } ?: READ
    }
}

/** Mức tự chấm sau mỗi thẻ: 0 = sai, 1 = khó, 2 = được, 3 = dễ. */
enum class Grade(val value: Int) {
    AGAIN(0),
    HARD(1),
    GOOD(2),
    EASY(3)
}

/** Một thẻ ôn tập = một từ x một kỹ năng. Thời gian tính bằng mili giây. */
data class SrsCard(
    val wordId: String,
    val skill: Skill,
    val ease: Double = SrsEngine.START_EASE,
    val intervalDays: Int = 0,
    val reps: Int = 0,
    val lapses: Int = 0,
    val due: Long,
    val updated: Long
) {
    val id: String get() = idOf(wordId, skill)

    companion object {
        fun idOf(wordId: String, skill: Skill) = "$wordId:${skill.key}"
    }
}

/**
 * Thuật toán SM-2 rút gọn, chuyển từ lib/srs.ts của bản web để tiến độ hai bản tính giống nhau.
 * Hàm thuần (pure function): cùng đầu vào luôn cho cùng kết quả nên dễ viết unit test.
 */
object SrsEngine {
    const val DAY_MS = 86_400_000L
    const val START_EASE = 2.5
    const val MIN_EASE = 1.3
    /** Trả lời sai thì 10 phút sau gặp lại. */
    const val RELEARN_MS = 10 * 60_000L

    fun newCard(wordId: String, skill: Skill, now: Long) =
        SrsCard(wordId = wordId, skill = skill, due = now, updated = now)

    fun review(prev: SrsCard?, wordId: String, skill: Skill, grade: Grade, now: Long): SrsCard {
        val card = prev ?: newCard(wordId, skill, now)
        var ease = card.ease
        var interval = card.intervalDays
        var reps = card.reps
        var lapses = card.lapses

        if (grade == Grade.AGAIN) {
            reps = 0
            lapses += 1
            interval = 0
            ease = max(MIN_EASE, ease - 0.2)
        } else {
            reps += 1
            interval = when (reps) {
                1 -> if (grade == Grade.EASY) 3 else 1
                2 -> if (grade == Grade.HARD) 3 else 6
                else -> {
                    val factor = when (grade) {
                        Grade.HARD -> 0.8
                        Grade.EASY -> 1.3
                        else -> 1.0
                    }
                    (interval * ease * factor).roundToInt()
                }
            }
            ease = max(
                MIN_EASE,
                ease + when (grade) {
                    Grade.HARD -> -0.15
                    Grade.EASY -> 0.15
                    else -> 0.0
                }
            )
        }
        val due = if (grade == Grade.AGAIN) now + RELEARN_MS else now + interval * DAY_MS
        return card.copy(
            ease = ease,
            intervalDays = interval,
            reps = reps,
            lapses = lapses,
            due = due,
            updated = now
        )
    }

    /** Thẻ "thuộc lâu" khi khoảng cách ôn từ 21 ngày trở lên. */
    fun isMature(card: SrsCard) = card.intervalDays >= 21
}
