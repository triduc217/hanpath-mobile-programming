package com.hust.hanpath.domain.stats

/**
 * Thành tích (huy chương) của người học, tính hoàn toàn từ số liệu đã có (Room + DataStore),
 * không lưu thêm gì: mở app trên máy mới với cùng dữ liệu thì ra cùng kết quả.
 *
 * Mỗi thành tích có một con số hiện tại và một mốc; đạt mốc là mở huy chương. Logic thuần Kotlin
 * (không phụ thuộc Android) để kiểm thử bằng JUnit.
 */
enum class AchievementKind(val target: Int) {
    FIRST_WORD(1),
    WORDS_100(100),
    WORDS_500(500),
    STREAK_3(3),
    STREAK_7(7),
    STREAK_30(30),
    REVIEWS_500(500),
    FIRST_EXAM(1),
    PERFECT_EXAM(1),
    BOOKMARKS_10(10)
}

data class Achievement(val kind: AchievementKind, val current: Int) {
    val target: Int get() = kind.target
    val earned: Boolean get() = current >= target
    /** 0..1, dùng cho thanh tiến độ của huy chương chưa mở. */
    val progress: Float get() = (current.coerceAtMost(target)) / target.toFloat()
}

/** Số liệu đầu vào của [Achievements.compute]. */
data class AchievementInput(
    val learnedWords: Int,
    /** Chuỗi ngày học dài nhất đã biết (ít nhất là chuỗi hiện tại). */
    val streak: Int,
    val totalReviews: Int,
    val examsTaken: Int,
    val perfectExams: Int,
    val bookmarks: Int
)

object Achievements {

    fun compute(input: AchievementInput): List<Achievement> = AchievementKind.entries.map { kind ->
        val current = when (kind) {
            AchievementKind.FIRST_WORD, AchievementKind.WORDS_100, AchievementKind.WORDS_500 -> input.learnedWords
            AchievementKind.STREAK_3, AchievementKind.STREAK_7, AchievementKind.STREAK_30 -> input.streak
            AchievementKind.REVIEWS_500 -> input.totalReviews
            AchievementKind.FIRST_EXAM -> input.examsTaken
            AchievementKind.PERFECT_EXAM -> input.perfectExams
            AchievementKind.BOOKMARKS_10 -> input.bookmarks
        }
        Achievement(kind, current.coerceAtLeast(0))
    }

    /** Thành tích chưa đạt gần xong nhất: gợi ý "sắp mở" cho người học. */
    fun nextUp(list: List<Achievement>): Achievement? =
        list.filter { !it.earned }.maxByOrNull { it.progress }
}
