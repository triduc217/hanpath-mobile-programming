package com.hust.hanpath.data.repository

import com.hust.hanpath.data.local.LevelCount
import com.hust.hanpath.data.local.SkillCount
import com.hust.hanpath.data.local.SrsDao
import com.hust.hanpath.data.local.StudyDayDao
import com.hust.hanpath.data.local.StudyDayEntity
import com.hust.hanpath.data.local.toEntity
import com.hust.hanpath.data.local.toModel
import com.hust.hanpath.domain.srs.Grade
import com.hust.hanpath.domain.srs.Skill
import com.hust.hanpath.domain.srs.SrsCard
import com.hust.hanpath.domain.srs.SrsEngine
import com.hust.hanpath.domain.stats.StudyStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.TimeZone

/** Đồng hồ tách riêng để test được (truyền đồng hồ giả). */
interface Clock {
    fun now(): Long
    fun today(): Long = StudyStats.dayIndex(now(), TimeZone.getDefault().getOffset(now()))

    object System : Clock {
        override fun now(): Long = java.lang.System.currentTimeMillis()
    }
}

/** Ôn tập lặp lại ngắt quãng (SRS) và nhật ký ngày học. */
interface StudyRepository {
    /** Đưa các từ vừa học vào ôn tập: tạo 4 thẻ (đọc, nghe, viết, nói) cho mỗi từ chưa có thẻ. */
    suspend fun learnWords(wordIds: List<String>): Int
    suspend fun dueCards(skills: Set<Skill>, limit: Int): List<SrsCard>
    suspend fun grade(card: SrsCard, grade: Grade): SrsCard
    /** Ghi nhận hoạt động học khác (làm bài kiểm tra, luyện đề) vào nhật ký ngày. */
    suspend fun recordActivity(answered: Int, correct: Int)
    fun dueCount(now: Long, skills: Set<Skill>): Flow<Int>
    fun learnedWordCount(): Flow<Int>
    fun learnedByLevel(): Flow<Map<Int, Int>>
    fun skillCounts(): Flow<List<SkillCount>>
    fun studyDays(): Flow<List<StudyDayEntity>>
    fun cardsForWord(wordId: String): Flow<List<SrsCard>>
    suspend fun resetAll()
}

class OfflineStudyRepository(
    private val srsDao: SrsDao,
    private val studyDayDao: StudyDayDao,
    private val clock: Clock = Clock.System
) : StudyRepository {

    override suspend fun learnWords(wordIds: List<String>): Int {
        if (wordIds.isEmpty()) return 0
        val existing = wordIds.chunked(500).flatMap { srsDao.existingWordIds(it) }.toSet()
        val fresh = wordIds.distinct().filterNot { it in existing }
        val now = clock.now()
        val cards = fresh.flatMap { id ->
            Skill.entries.map { skill -> SrsEngine.newCard(id, skill, now).toEntity() }
        }
        if (cards.isNotEmpty()) srsDao.upsertAll(cards)
        if (fresh.isNotEmpty()) updateToday { it.copy(newWords = it.newWords + fresh.size) }
        return fresh.size
    }

    override suspend fun dueCards(skills: Set<Skill>, limit: Int): List<SrsCard> =
        srsDao.dueCards(clock.now(), skills.map { it.key }, limit).map { it.toModel() }

    override suspend fun grade(card: SrsCard, grade: Grade): SrsCard {
        val next = SrsEngine.review(card, card.wordId, card.skill, grade, clock.now())
        srsDao.upsert(next.toEntity())
        updateToday {
            it.copy(
                reviews = it.reviews + 1,
                correct = it.correct + if (grade == Grade.AGAIN) 0 else 1
            )
        }
        return next
    }

    override suspend fun recordActivity(answered: Int, correct: Int) {
        if (answered <= 0) return
        updateToday { it.copy(reviews = it.reviews + answered, correct = it.correct + correct) }
    }

    private suspend fun updateToday(change: (StudyDayEntity) -> StudyDayEntity) {
        val today = clock.today()
        val current = studyDayDao.get(today) ?: StudyDayEntity(day = today)
        studyDayDao.upsert(change(current))
    }

    override fun dueCount(now: Long, skills: Set<Skill>): Flow<Int> =
        srsDao.dueCount(now, skills.map { it.key })

    override fun learnedWordCount(): Flow<Int> = srsDao.learnedWordCount()

    override fun learnedByLevel(): Flow<Map<Int, Int>> =
        srsDao.learnedByLevel().map { list: List<LevelCount> -> list.associate { it.level to it.count } }

    override fun skillCounts(): Flow<List<SkillCount>> = srsDao.skillCounts()

    override fun studyDays(): Flow<List<StudyDayEntity>> = studyDayDao.all()

    override fun cardsForWord(wordId: String): Flow<List<SrsCard>> =
        srsDao.cardsForWord(wordId).map { list -> list.map { it.toModel() } }

    override suspend fun resetAll() {
        srsDao.clear()
        studyDayDao.clear()
    }
}
