package com.hust.hanpath.domain.model

import com.hust.hanpath.domain.exam.ExamRound
import com.hust.hanpath.domain.quiz.QuizWord
import com.hust.hanpath.domain.text.TextUtils

/** Thông tin một chữ Hán trong từ: bộ thủ, cấu tạo, giải nghĩa cấu tạo. */
data class CharInfo(val char: String, val radical: String, val decomposition: String, val explain: String)

/** Một từ vựng HSK (model dùng cho UI, tách khỏi entity của Room). */
data class Word(
    val id: String,
    val level: Int,
    val order: Int,
    val hanzi: String,
    val traditional: String,
    val pinyin: String,
    val meaningVi: String,
    val meaningEn: String,
    val partsOfSpeech: List<String>,
    val chars: List<CharInfo>
) {
    /** Ưu tiên nghĩa tiếng Việt; vài từ hiếm chưa có thì dùng nghĩa tiếng Anh. */
    val meaning: String get() = meaningVi.ifBlank { meaningEn }
    val shortMeaning: String get() = TextUtils.shortMeaning(meaning)

    fun toQuizWord() = QuizWord(id = id, hanzi = hanzi, pinyin = pinyin, meaning = meaning)
}

/** Câu ví dụ kèm chú giải từng từ. */
data class Gloss(val word: String, val meaning: String)
data class ExampleSentence(val hanzi: String, val pinyin: String, val glosses: List<Gloss>)

/** Một điểm ngữ pháp trong đề cương HSK 3.0 của cấp (nhóm và nhãn đã dịch sang tiếng Việt). */
data class GrammarPoint(
    val category: String,
    val categoryZh: String,
    val detail: String,
    val content: String,
    val contentVi: String = ""
)

/** Bài đọc phân cấp. */
data class ReadingWord(val hanzi: String, val pinyin: String, val meaning: String)
data class ReadingSentence(val hanzi: String, val glosses: List<Gloss>, val words: List<ReadingWord>)
data class Reading(
    val id: String,
    val level: Int,
    val title: String,
    val titlePinyin: String,
    val charCount: Int,
    val sentences: List<ReadingSentence>
)

/** Một bộ đề luyện của một cấp. */
data class ExamSet(
    val level: Int,
    val key: String,
    val skill: String,
    val title: String,
    val description: String,
    val count: Int,
    /** Số đoạn hội thoại (0 nếu mỗi câu đứng riêng). */
    val groups: Int = 0
) {
    /** Số câu dạng này góp vào đề tổng hợp: một đoạn hội thoại, hoặc vài câu lẻ. */
    val mixedShare: Int get() = if (groups > 0) (count + groups - 1) / groups else minOf(count, ExamRound.MIXED_PER_SET)
}
