package com.hust.hanpath.data.repository

import com.hust.hanpath.data.local.BookmarkDao
import com.hust.hanpath.data.local.BookmarkEntity
import com.hust.hanpath.data.local.BookmarkedWord
import com.hust.hanpath.data.local.ExamResultEntity
import com.hust.hanpath.data.local.LessonProgressEntity
import com.hust.hanpath.data.local.ProgressDao
import com.hust.hanpath.data.local.UnitProgressEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Tiến độ lộ trình (bài từ vựng, bài giáo trình), kết quả luyện đề và sổ tay từ. */
interface ProgressRepository {
    fun lessonsDone(level: Int): Flow<Map<Int, Double>>
    fun allLessons(): Flow<List<LessonProgressEntity>>
    suspend fun completeLesson(level: Int, lessonIndex: Int, score: Double)

    fun units(): Flow<Map<Int, UnitProgressEntity>>
    suspend fun updateUnit(unit: Int, change: (UnitProgressEntity) -> UnitProgressEntity)
    suspend fun recordUnitTest(unit: Int, score: Double)

    suspend fun saveExam(result: ExamResultEntity)
    fun recentExams(limit: Int = 20): Flow<List<ExamResultEntity>>
    fun examsForLevel(level: Int): Flow<List<ExamResultEntity>>

    fun observeBookmark(wordId: String): Flow<BookmarkEntity?>
    fun bookmarks(): Flow<List<BookmarkedWord>>
    fun bookmarkCount(): Flow<Int>
    suspend fun addBookmark(wordId: String, note: String = "")
    suspend fun updateBookmarkNote(bookmark: BookmarkEntity, note: String)
    suspend fun removeBookmark(bookmark: BookmarkEntity)

    suspend fun resetAll()
}

class OfflineProgressRepository(
    private val progressDao: ProgressDao,
    private val bookmarkDao: BookmarkDao,
    private val clock: Clock = Clock.System
) : ProgressRepository {

    override fun lessonsDone(level: Int): Flow<Map<Int, Double>> =
        progressDao.lessons(level).map { list -> list.associate { it.lessonIndex to it.quizScore } }

    override fun allLessons(): Flow<List<LessonProgressEntity>> = progressDao.allLessons()

    override suspend fun completeLesson(level: Int, lessonIndex: Int, score: Double) {
        progressDao.upsertLesson(LessonProgressEntity(level, lessonIndex, score, clock.now()))
    }

    override fun units(): Flow<Map<Int, UnitProgressEntity>> =
        progressDao.units().map { list -> list.associateBy { it.unit } }

    override suspend fun updateUnit(unit: Int, change: (UnitProgressEntity) -> UnitProgressEntity) {
        val current = progressDao.unit(unit) ?: UnitProgressEntity(unit = unit)
        progressDao.upsertUnit(change(current))
    }

    override suspend fun recordUnitTest(unit: Int, score: Double) = updateUnit(unit) {
        it.copy(
            bestScore = maxOf(it.bestScore, score),
            lastScore = score,
            attempts = it.attempts + 1
        )
    }

    override suspend fun saveExam(result: ExamResultEntity) {
        progressDao.insertExam(result)
    }

    override fun recentExams(limit: Int) = progressDao.recentExams(limit)
    override fun examsForLevel(level: Int) = progressDao.examsForLevel(level)

    override fun observeBookmark(wordId: String) = bookmarkDao.observe(wordId)
    override fun bookmarks() = bookmarkDao.all()
    override fun bookmarkCount() = bookmarkDao.count()

    override suspend fun addBookmark(wordId: String, note: String) {
        bookmarkDao.insert(BookmarkEntity(wordId = wordId, note = note, createdAt = clock.now()))
    }

    override suspend fun updateBookmarkNote(bookmark: BookmarkEntity, note: String) {
        bookmarkDao.update(bookmark.copy(note = note))
    }

    override suspend fun removeBookmark(bookmark: BookmarkEntity) {
        bookmarkDao.delete(bookmark)
    }

    override suspend fun resetAll() {
        progressDao.clearLessons()
        progressDao.clearUnits()
        progressDao.clearExams()
    }
}
