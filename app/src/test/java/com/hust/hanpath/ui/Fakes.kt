package com.hust.hanpath.ui

import com.hust.hanpath.data.content.AnswerKeyDto
import com.hust.hanpath.data.content.GrammarSlideDto
import com.hust.hanpath.data.content.UnitDto
import com.hust.hanpath.data.local.BookmarkEntity
import com.hust.hanpath.data.local.BookmarkedWord
import com.hust.hanpath.data.local.ExamResultEntity
import com.hust.hanpath.data.local.LessonProgressEntity
import com.hust.hanpath.data.local.SkillCount
import com.hust.hanpath.data.local.StudyDayEntity
import com.hust.hanpath.data.local.UnitProgressEntity
import com.hust.hanpath.data.repository.ContentRepository
import com.hust.hanpath.data.repository.ProgressRepository
import com.hust.hanpath.data.repository.StudyRepository
import com.hust.hanpath.data.repository.VocabularyRepository
import com.hust.hanpath.domain.exam.ExamQuestion
import com.hust.hanpath.domain.model.ExamSet
import com.hust.hanpath.domain.model.ExampleSentence
import com.hust.hanpath.domain.model.GrammarPoint
import com.hust.hanpath.domain.model.Reading
import com.hust.hanpath.domain.model.Word
import com.hust.hanpath.domain.search.SearchQuery
import com.hust.hanpath.domain.srs.Grade
import com.hust.hanpath.domain.srs.Skill
import com.hust.hanpath.domain.srs.SrsCard
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/*
 * Bản giả (fake) của các repository. ViewModel chỉ phụ thuộc interface nên test thay được
 * dữ liệu thật bằng dữ liệu trong bộ nhớ — đúng mục đích của Dependency Injection (Bài 8).
 */

fun word(id: String, hanzi: String, pinyin: String, vi: String, level: Int = 1, order: Int = 0) =
    Word(id, level, order, hanzi, hanzi, pinyin, vi, "", emptyList(), emptyList())

val sampleWords = listOf(
    word("1-0001", "你", "nǐ", "bạn", order = 0),
    word("1-0002", "好", "hǎo", "tốt", order = 1),
    word("1-0003", "我", "wǒ", "tôi", order = 2),
    word("1-0004", "是", "shì", "là", order = 3),
    word("1-0005", "人", "rén", "người", order = 4)
)

class FakeVocabularyRepository(private val words: List<Word> = sampleWords) : VocabularyRepository {
    override suspend fun ensureSeeded(onProgress: (Float) -> Unit) = onProgress(1f)
    override fun levelCounts(): Flow<Map<Int, Int>> = flowOf(words.groupingBy { it.level }.eachCount())
    override suspend fun lessonWords(level: Int, lessonIndex: Int) =
        words.filter { it.level == level }.drop(lessonIndex * 15).take(15)
    override suspend fun levelWords(level: Int) = words.filter { it.level == level }
    override fun observeWord(id: String): Flow<Word?> = flowOf(words.firstOrNull { it.id == id })
    override suspend fun getWord(id: String) = words.firstOrNull { it.id == id }
    override suspend fun getWords(ids: List<String>) = ids.mapNotNull { id -> words.firstOrNull { it.id == id } }
    override suspend fun randomWords(level: Int, count: Int) = words.take(count)
    override fun search(query: SearchQuery, level: Int, limit: Int): Flow<List<Word>> =
        flowOf(words.filter { it.hanzi.contains(query.hanzi.ifEmpty { "\u0000" }) || it.pinyin.contains(query.raw) })
    override suspend fun unitWords(unit: Int) = words
}

class FakeStudyRepository : StudyRepository {
    val learned = mutableListOf<String>()
    val graded = mutableListOf<Pair<SrsCard, Grade>>()
    var activity = 0 to 0

    override suspend fun learnWords(wordIds: List<String>): Int {
        val fresh = wordIds.filterNot { it in learned }
        learned += fresh
        return fresh.size
    }
    override suspend fun dueCards(skills: Set<Skill>, limit: Int): List<SrsCard> = emptyList()
    override suspend fun grade(card: SrsCard, grade: Grade): SrsCard = card.also { graded += it to grade }
    override suspend fun recordActivity(answered: Int, correct: Int) {
        activity = (activity.first + answered) to (activity.second + correct)
    }
    override fun dueCount(now: Long, skills: Set<Skill>): Flow<Int> = flowOf(0)
    override fun learnedWordCount(): Flow<Int> = flowOf(learned.size)
    override fun learnedByLevel(): Flow<Map<Int, Int>> = flowOf(emptyMap())
    override fun skillCounts(): Flow<List<SkillCount>> = flowOf(emptyList())
    override fun studyDays(): Flow<List<StudyDayEntity>> = flowOf(emptyList())
    override fun cardsForWord(wordId: String): Flow<List<SrsCard>> = flowOf(emptyList())
    override suspend fun resetAll() = learned.clear()
}

class FakeProgressRepository : ProgressRepository {
    val lessons = MutableStateFlow<List<LessonProgressEntity>>(emptyList())
    private val unitMap = MutableStateFlow<Map<Int, UnitProgressEntity>>(emptyMap())
    val exams = mutableListOf<ExamResultEntity>()

    override fun lessonsDone(level: Int) =
        lessons.map { list -> list.filter { it.level == level }.associate { it.lessonIndex to it.quizScore } }
    override fun allLessons(): Flow<List<LessonProgressEntity>> = lessons
    override suspend fun completeLesson(level: Int, lessonIndex: Int, score: Double) {
        lessons.value = lessons.value + LessonProgressEntity(level, lessonIndex, score, 0L)
    }
    override fun units(): Flow<Map<Int, UnitProgressEntity>> = unitMap
    override suspend fun updateUnit(unit: Int, change: (UnitProgressEntity) -> UnitProgressEntity) {
        unitMap.value = unitMap.value + (unit to change(unitMap.value[unit] ?: UnitProgressEntity(unit)))
    }
    override suspend fun recordUnitTest(unit: Int, score: Double) =
        updateUnit(unit) { it.copy(bestScore = maxOf(it.bestScore, score), attempts = it.attempts + 1) }
    override suspend fun saveExam(result: ExamResultEntity) { exams += result }
    override fun recentExams(limit: Int): Flow<List<ExamResultEntity>> = flowOf(exams)
    override fun examsForLevel(level: Int): Flow<List<ExamResultEntity>> = flowOf(exams.filter { it.level == level })
    override fun observeBookmark(wordId: String): Flow<BookmarkEntity?> = flowOf(null)
    override fun bookmarks(): Flow<List<BookmarkedWord>> = flowOf(emptyList())
    override fun bookmarkCount(): Flow<Int> = flowOf(0)
    override suspend fun addBookmark(wordId: String, note: String) = Unit
    override suspend fun updateBookmarkNote(bookmark: BookmarkEntity, note: String) = Unit
    override suspend fun removeBookmark(bookmark: BookmarkEntity) = Unit
    override suspend fun resetAll() { lessons.value = emptyList() }
}

class FakeContentRepository(
    private val questions: List<ExamQuestion> = emptyList(),
    private val skill: String = "doc"
) : ContentRepository {
    override suspend fun examples(wordId: String, limit: Int): List<ExampleSentence> = emptyList()
    override suspend fun grammarPoints(level: Int): List<GrammarPoint> = emptyList()
    override suspend fun readings(): List<Reading> = emptyList()
    override suspend fun reading(id: String): Reading? = null
    override suspend fun units(): List<UnitDto> = emptyList()
    override suspend fun unit(n: Int): UnitDto? = null
    override suspend fun grammarSlides(unit: Int): List<GrammarSlideDto> = emptyList()
    override suspend fun answerKeys(unit: Int): Map<Int, AnswerKeyDto> = emptyMap()
    override suspend fun examSets(level: Int): List<ExamSet> = listOf(ExamSet(level, skill, skill, "Đọc hiểu", "", questions.size))
    override suspend fun examQuestions(level: Int, setKey: String): List<ExamQuestion> = questions
    override fun hasAudio(fileName: String): Boolean = false
}
