package com.hust.hanpath.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/*
 * DAO (Data Access Object): Room sinh mã thực thi lúc biên dịch và kiểm tra cú pháp SQL (Bài 9).
 * Hàm trả về Flow tự phát dữ liệu mới mỗi khi bảng thay đổi; hàm suspend chạy một lần.
 */

@Dao
interface WordDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(words: List<WordEntity>)

    @Query("SELECT COUNT(*) FROM words")
    suspend fun count(): Int

    @Query("SELECT * FROM words WHERE id = :id")
    fun observe(id: String): Flow<WordEntity?>

    @Query("SELECT * FROM words WHERE id = :id")
    suspend fun get(id: String): WordEntity?

    @Query("SELECT * FROM words WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<String>): List<WordEntity>

    @Query("SELECT * FROM words WHERE level = :level AND ord >= 0 ORDER BY ord LIMIT :limit OFFSET :offset")
    suspend fun lessonWords(level: Int, offset: Int, limit: Int): List<WordEntity>

    @Query("SELECT * FROM words WHERE level = :level AND ord >= 0 ORDER BY ord")
    suspend fun levelWords(level: Int): List<WordEntity>

    @Query("SELECT level, COUNT(*) AS count FROM words WHERE ord >= 0 GROUP BY level")
    fun levelCounts(): Flow<List<LevelCount>>

    @Query("SELECT * FROM words WHERE level = :level AND ord >= 0 ORDER BY RANDOM() LIMIT :limit")
    suspend fun randomWords(level: Int, limit: Int): List<WordEntity>

    /**
     * Tra cứu: chữ Hán chứa chuỗi gõ vào, hoặc pinyin bắt đầu bằng chuỗi gõ vào,
     * hoặc nghĩa (Việt không dấu / Anh) chứa chuỗi gõ vào. Kết quả khớp đúng xếp trước.
     */
    @Query(
        """
        SELECT * FROM words
        WHERE (:level = 0 OR level = :level)
          AND (
            (:isHan = 1 AND hanzi LIKE '%' || :han || '%')
            OR (:isHan = 0 AND (
                 (:py != '' AND pinyin_key LIKE :py || '%')
                 OR (:vi != '' AND vi_key LIKE '%' || :vi || '%')
                 OR (:raw != '' AND meaning_en LIKE '%' || :raw || '%')))
          )
        ORDER BY
          CASE
            WHEN hanzi = :han OR pinyin_key = :py OR vi_key = :vi THEN 0
            WHEN (:py != '' AND pinyin_key LIKE :py || '%') OR (:han != '' AND hanzi LIKE :han || '%') THEN 1
            ELSE 2
          END,
          level, ord
        LIMIT :limit
        """
    )
    fun search(
        isHan: Boolean,
        han: String,
        py: String,
        vi: String,
        raw: String,
        level: Int,
        limit: Int
    ): Flow<List<WordEntity>>
}

@Dao
interface SrsDao {
    @Upsert
    suspend fun upsert(card: SrsCardEntity)

    @Upsert
    suspend fun upsertAll(cards: List<SrsCardEntity>)

    @Query("SELECT * FROM srs_cards WHERE id = :id")
    suspend fun get(id: String): SrsCardEntity?

    @Query("SELECT * FROM srs_cards WHERE due <= :now AND skill IN (:skills) ORDER BY due LIMIT :limit")
    suspend fun dueCards(now: Long, skills: List<String>, limit: Int): List<SrsCardEntity>

    @Query("SELECT COUNT(*) FROM srs_cards WHERE due <= :now AND skill IN (:skills)")
    fun dueCount(now: Long, skills: List<String>): Flow<Int>

    @Query("SELECT COUNT(DISTINCT word_id) FROM srs_cards")
    fun learnedWordCount(): Flow<Int>

    @Query(
        """
        SELECT w.level AS level, COUNT(DISTINCT c.word_id) AS count
        FROM srs_cards c INNER JOIN words w ON w.id = c.word_id
        WHERE w.ord >= 0
        GROUP BY w.level
        """
    )
    fun learnedByLevel(): Flow<List<LevelCount>>

    @Query(
        """
        SELECT skill, COUNT(*) AS total,
               SUM(CASE WHEN interval_days >= 21 THEN 1 ELSE 0 END) AS mature
        FROM srs_cards GROUP BY skill
        """
    )
    fun skillCounts(): Flow<List<SkillCount>>

    @Query("SELECT * FROM srs_cards WHERE word_id = :wordId")
    fun cardsForWord(wordId: String): Flow<List<SrsCardEntity>>

    @Query("SELECT DISTINCT word_id FROM srs_cards WHERE word_id IN (:ids)")
    suspend fun existingWordIds(ids: List<String>): List<String>

    @Query("DELETE FROM srs_cards")
    suspend fun clear()
}

@Dao
interface StudyDayDao {
    @Query("SELECT * FROM study_days WHERE day = :day")
    suspend fun get(day: Long): StudyDayEntity?

    @Upsert
    suspend fun upsert(day: StudyDayEntity)

    @Query("SELECT * FROM study_days ORDER BY day")
    fun all(): Flow<List<StudyDayEntity>>

    @Query("DELETE FROM study_days")
    suspend fun clear()
}

@Dao
interface ProgressDao {
    @Upsert
    suspend fun upsertLesson(lesson: LessonProgressEntity)

    @Query("SELECT * FROM lesson_progress WHERE level = :level")
    fun lessons(level: Int): Flow<List<LessonProgressEntity>>

    @Query("SELECT * FROM lesson_progress ORDER BY completed_at DESC")
    fun allLessons(): Flow<List<LessonProgressEntity>>

    @Query("SELECT * FROM unit_progress")
    fun units(): Flow<List<UnitProgressEntity>>

    @Query("SELECT * FROM unit_progress WHERE unit = :unit")
    suspend fun unit(unit: Int): UnitProgressEntity?

    @Upsert
    suspend fun upsertUnit(unit: UnitProgressEntity)

    @Insert
    suspend fun insertExam(result: ExamResultEntity): Long

    @Query("SELECT * FROM exam_results ORDER BY taken_at DESC LIMIT :limit")
    fun recentExams(limit: Int): Flow<List<ExamResultEntity>>

    @Query("SELECT * FROM exam_results WHERE level = :level ORDER BY taken_at DESC")
    fun examsForLevel(level: Int): Flow<List<ExamResultEntity>>

    @Query("DELETE FROM lesson_progress")
    suspend fun clearLessons()

    @Query("DELETE FROM unit_progress")
    suspend fun clearUnits()

    @Query("DELETE FROM exam_results")
    suspend fun clearExams()
}

@Dao
interface BookmarkDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bookmark: BookmarkEntity)

    @Update
    suspend fun update(bookmark: BookmarkEntity): Int

    @Delete
    suspend fun delete(bookmark: BookmarkEntity): Int

    @Query("SELECT * FROM bookmarks WHERE word_id = :wordId")
    fun observe(wordId: String): Flow<BookmarkEntity?>

    @Query(
        """
        SELECT w.id, w.hanzi, w.pinyin, w.meaning_vi, w.meaning_en, w.level, b.note
        FROM bookmarks b INNER JOIN words w ON w.id = b.word_id
        ORDER BY b.created_at DESC
        """
    )
    fun all(): Flow<List<BookmarkedWord>>

    @Query("SELECT COUNT(*) FROM bookmarks")
    fun count(): Flow<Int>
}

@Dao
interface StrokeDao {
    @Query("SELECT * FROM stroke_cache WHERE hanzi_char = :char")
    suspend fun get(char: String): StrokeCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: StrokeCacheEntity)
}
