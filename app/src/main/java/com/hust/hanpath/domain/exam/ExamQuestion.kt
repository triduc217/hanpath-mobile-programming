package com.hust.hanpath.domain.exam

import com.hust.hanpath.domain.text.TextUtils

/** Một dòng hội thoại trong bài nghe. */
data class DialogLine(val speaker: String, val zh: String, val py: String, val vi: String)

/**
 * Câu hỏi thuộc một đoạn hội thoại: cả đoạn có [size] câu hỏi, câu này đứng thứ [position] (từ 1).
 * Các câu cùng [groupId] phải đi liền nhau, đúng thứ tự, để người học chỉ nghe đoạn đó một lần.
 */
data class DialogContext(val groupId: String, val title: String, val scene: String, val position: Int, val size: Int)

/**
 * Dạng "chữ thiếu bộ phận": chữ thứ [mark] trong câu chỉ hiện phần [shown]; đáp án ghép lại thành [full].
 * Giao diện phải che chữ đó, không được in cả câu ra (sẽ lộ đáp án).
 */
data class MissingPart(val mark: Int, val shown: String, val full: String)

/**
 * Câu hỏi luyện đề, chuyển từ dữ liệu luyende-N.json của bản web.
 * Bốn dạng: chọn đáp án (MC), đúng/sai (TF), sắp xếp từ thành câu (ORDER), gõ chữ Hán (TYPE).
 */
sealed interface ExamQuestion {
    val id: String
    val prompt: String
    val explain: String
    /** Câu/từ cần đọc lên cho bài nghe (null nếu không phải bài nghe). */
    val audio: String?

    data class MultipleChoice(
        override val id: String,
        override val prompt: String,
        override val explain: String,
        override val audio: String?,
        val stem: String?,
        val stemPinyin: String?,
        val passage: String?,
        val script: List<DialogLine>,
        val options: List<String>,
        val answer: Int,
        /** Nghĩa tiếng Việt của câu hỏi (hiện sau khi trả lời). */
        val stemTranslation: String? = null,
        val dialog: DialogContext? = null,
        /** Dòng lời thoại chứa đáp án (từ 0), để tô lên khi xem lại. */
        val answerLine: Int? = null,
        val missingPart: MissingPart? = null
    ) : ExamQuestion

    data class TrueFalse(
        override val id: String,
        override val prompt: String,
        override val explain: String,
        override val audio: String?,
        val text: String,
        val answer: Boolean
    ) : ExamQuestion

    data class Order(
        override val id: String,
        override val prompt: String,
        override val explain: String,
        val tokens: List<String>,
        val ending: String,
        val answer: String
    ) : ExamQuestion {
        override val audio: String? get() = null
    }

    data class Type(
        override val id: String,
        override val prompt: String,
        override val explain: String,
        val stem: String,
        val answer: String,
        /** Pinyin cả câu khi chỗ trống trong [stem] không ghi sẵn pinyin. */
        val stemPinyin: String? = null
    ) : ExamQuestion {
        override val audio: String? get() = null
    }
}

/** Câu trả lời của người học cho từng dạng. */
sealed interface ExamAnswer {
    data class Choice(val index: Int) : ExamAnswer
    data class Bool(val value: Boolean) : ExamAnswer
    data class Tokens(val ordered: List<String>) : ExamAnswer
    data class Text(val value: String) : ExamAnswer
}

object ExamGrader {
    fun isCorrect(q: ExamQuestion, a: ExamAnswer): Boolean = when (q) {
        is ExamQuestion.MultipleChoice -> a is ExamAnswer.Choice && a.index == q.answer
        is ExamQuestion.TrueFalse -> a is ExamAnswer.Bool && a.value == q.answer
        is ExamQuestion.Order -> a is ExamAnswer.Tokens &&
            TextUtils.normalizeAnswer(a.ordered.joinToString("")) == TextUtils.normalizeAnswer(q.answer)
        is ExamQuestion.Type -> a is ExamAnswer.Text &&
            TextUtils.normalizeAnswer(a.value).isNotEmpty() &&
            TextUtils.normalizeAnswer(a.value) == TextUtils.normalizeAnswer(q.answer)
    }

    /** Đáp án đúng viết thành chữ để hiện sau khi chấm. */
    fun correctText(q: ExamQuestion): String = when (q) {
        is ExamQuestion.MultipleChoice -> q.options.getOrElse(q.answer) { "" }
        is ExamQuestion.TrueFalse -> q.answer.toString()
        is ExamQuestion.Order -> q.answer + q.ending
        is ExamQuestion.Type -> q.answer
    }
}
