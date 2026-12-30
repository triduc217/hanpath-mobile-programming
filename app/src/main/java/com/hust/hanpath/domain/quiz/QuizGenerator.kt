package com.hust.hanpath.domain.quiz

import com.hust.hanpath.domain.text.TextUtils
import kotlin.random.Random

/** Dữ liệu tối thiểu của một từ để ra câu hỏi (tách khỏi Room để domain không phụ thuộc Android). */
data class QuizWord(
    val id: String,
    val hanzi: String,
    val pinyin: String,
    val meaning: String
) {
    val shortMeaning: String get() = TextUtils.shortMeaning(meaning)
}

enum class QuestionKind {
    /** Thấy chữ Hán, chọn nghĩa. */
    HANZI_TO_MEANING,
    /** Thấy nghĩa, chọn chữ Hán. */
    MEANING_TO_HANZI,
    /** Nghe phát âm, chọn chữ Hán. */
    LISTEN_TO_HANZI,
    /** Nhìn ảnh minh hoạ, chọn chữ Hán (bản 1.7, chỉ cho từ có ảnh). */
    PICTURE_TO_HANZI
}

/** Câu hỏi trắc nghiệm 4 lựa chọn. [answer] là vị trí đáp án đúng trong [options]. */
data class ChoiceQuestion(
    val word: QuizWord,
    val kind: QuestionKind,
    val prompt: String,
    val options: List<String>,
    val answer: Int,
    val explain: String
) {
    fun isCorrect(choice: Int) = choice == answer
}

/** Sinh câu hỏi từ danh sách từ. Truyền [random] cố định để test cho kết quả lặp lại được. */
class QuizGenerator(private val random: Random = Random.Default) {

    fun question(
        word: QuizWord,
        pool: List<QuizWord>,
        kind: QuestionKind,
        optionCount: Int = 4
    ): ChoiceQuestion {
        val value: (QuizWord) -> String = when (kind) {
            QuestionKind.HANZI_TO_MEANING -> { w -> w.shortMeaning }
            else -> { w -> w.hanzi }
        }
        val correct = value(word)
        val distractors = pool.asSequence()
            .filter { it.id != word.id }
            .map(value)
            .filter { it.isNotBlank() && it != correct }
            .distinct()
            .toList()
            .shuffled(random)
            .take(optionCount - 1)
        val options = (distractors + correct).shuffled(random)
        val prompt = when (kind) {
            QuestionKind.HANZI_TO_MEANING -> word.hanzi
            QuestionKind.MEANING_TO_HANZI -> word.shortMeaning
            QuestionKind.LISTEN_TO_HANZI -> word.hanzi
            QuestionKind.PICTURE_TO_HANZI -> word.shortMeaning
        }
        return ChoiceQuestion(
            word = word,
            kind = kind,
            prompt = prompt,
            options = options,
            answer = options.indexOf(correct),
            explain = "${word.hanzi} (${word.pinyin}): ${word.shortMeaning}"
        )
    }

    /**
     * Bài kiểm tra nhanh sau mỗi bài từ: mỗi từ một câu, xen kẽ 3 dạng (nghĩa, chữ, nghe).
     * Từ có ảnh minh hoạ ([hasImage]) thì câu "thấy nghĩa, chọn chữ" đổi thành "nhìn ảnh, chọn chữ".
     */
    fun lessonQuiz(
        words: List<QuizWord>,
        pool: List<QuizWord> = words,
        hasImage: (String) -> Boolean = { false }
    ): List<ChoiceQuestion> {
        val kinds = listOf(QuestionKind.HANZI_TO_MEANING, QuestionKind.MEANING_TO_HANZI, QuestionKind.LISTEN_TO_HANZI)
        return words.shuffled(random).mapIndexed { i, w ->
            val kind = kinds[i % kinds.size].let {
                if (it == QuestionKind.MEANING_TO_HANZI && hasImage(w.id)) QuestionKind.PICTURE_TO_HANZI else it
            }
            question(w, pool, kind)
        }
    }
}

/** Kết quả một lượt làm bài. */
data class QuizScore(val correct: Int, val total: Int) {
    val ratio: Double get() = if (total == 0) 0.0 else correct.toDouble() / total
    val percent: Int get() = (ratio * 100).toInt()
}
