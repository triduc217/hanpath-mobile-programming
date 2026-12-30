package com.hust.hanpath.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * Các bảng của cơ sở dữ liệu Room (Bài 9). Mỗi data class là một bảng, mỗi đối tượng là một dòng.
 */

/** Từ vựng HSK 1 → 7–9 (10.969 từ), nạp một lần từ assets lúc mở app lần đầu. */
@Entity(
    tableName = "words",
    indices = [Index("level", "ord"), Index("pinyin_key"), Index("hanzi")]
)
data class WordEntity(
    @PrimaryKey val id: String,
    val level: Int,
    /** Thứ tự trong cấp (theo độ phổ biến). -1 = từ riêng của giáo trình, không nằm trong danh sách cấp. */
    val ord: Int,
    val hanzi: String,
    val traditional: String,
    val pinyin: String,
    /** Pinyin bỏ dấu, bỏ khoảng trắng: dùng để tra cứu ("nihao"). */
    @ColumnInfo(name = "pinyin_key") val pinyinKey: String,
    @ColumnInfo(name = "meaning_vi") val meaningVi: String,
    @ColumnInfo(name = "meaning_en") val meaningEn: String,
    /** Nghĩa tiếng Việt không dấu, chữ thường: dùng để tra cứu ("hoc sinh"). */
    @ColumnInfo(name = "vi_key") val viKey: String,
    /** Từ loại, nối bằng dấu phẩy. */
    val pos: String,
    /** Cấu tạo từng chữ, mã hoá bằng [CharInfoCodec]. */
    @ColumnInfo(name = "chars_info") val charsInfo: String
)

/** Thẻ ôn tập: một từ x một kỹ năng (đọc / nghe / viết / nói). */
@Entity(
    tableName = "srs_cards",
    indices = [Index("due"), Index("word_id")]
)
data class SrsCardEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "word_id") val wordId: String,
    val skill: String,
    val ease: Double,
    @ColumnInfo(name = "interval_days") val intervalDays: Int,
    val reps: Int,
    val lapses: Int,
    val due: Long,
    val updated: Long
)

/** Nhật ký từng ngày học: dùng cho chuỗi ngày học và biểu đồ 7 ngày. */
@Entity(tableName = "study_days")
data class StudyDayEntity(
    /** Chỉ số ngày theo giờ máy (số ngày kể từ 1/1/1970). */
    @PrimaryKey val day: Long,
    val reviews: Int = 0,
    val correct: Int = 0,
    @ColumnInfo(name = "new_words") val newWords: Int = 0
)

/** Bài từ vựng 15 từ đã học xong (theo cấp). */
@Entity(tableName = "lesson_progress", primaryKeys = ["level", "lesson_index"])
data class LessonProgressEntity(
    val level: Int,
    @ColumnInfo(name = "lesson_index") val lessonIndex: Int,
    @ColumnInfo(name = "quiz_score") val quizScore: Double,
    @ColumnInfo(name = "completed_at") val completedAt: Long
)

/** Tiến độ một bài giáo trình HSK 1–3. */
@Entity(tableName = "unit_progress")
data class UnitProgressEntity(
    @PrimaryKey val unit: Int,
    @ColumnInfo(name = "vocab_done") val vocabDone: Boolean = false,
    @ColumnInfo(name = "grammar_done") val grammarDone: Boolean = false,
    @ColumnInfo(name = "practice_done") val practiceDone: Boolean = false,
    @ColumnInfo(name = "best_score") val bestScore: Double = 0.0,
    @ColumnInfo(name = "last_score") val lastScore: Double = 0.0,
    val attempts: Int = 0
)

/** Một lần làm bài luyện đề. */
@Entity(tableName = "exam_results", indices = [Index("level", "set_key")])
data class ExamResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val level: Int,
    @ColumnInfo(name = "set_key") val setKey: String,
    @ColumnInfo(name = "set_title") val setTitle: String,
    val correct: Int,
    val total: Int,
    @ColumnInfo(name = "taken_at") val takenAt: Long
)

/** Sổ tay: từ người học đánh dấu để xem lại, kèm ghi chú riêng. */
@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey @ColumnInfo(name = "word_id") val wordId: String,
    val note: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long
)

/** Dữ liệu thứ tự nét tải từ mạng, lưu lại để lần sau xem không cần mạng. */
@Entity(tableName = "stroke_cache")
data class StrokeCacheEntity(
    @PrimaryKey @ColumnInfo(name = "hanzi_char") val char: String,
    val json: String,
    @ColumnInfo(name = "fetched_at") val fetchedAt: Long
)

/** Kết quả truy vấn gộp (không phải bảng). */
data class LevelCount(val level: Int, val count: Int)
data class SkillCount(val skill: String, val total: Int, val mature: Int)
data class BookmarkedWord(
    val id: String,
    val hanzi: String,
    val pinyin: String,
    @ColumnInfo(name = "meaning_vi") val meaningVi: String,
    @ColumnInfo(name = "meaning_en") val meaningEn: String,
    val level: Int,
    val note: String
)
