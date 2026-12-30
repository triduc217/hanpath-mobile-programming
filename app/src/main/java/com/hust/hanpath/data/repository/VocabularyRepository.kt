package com.hust.hanpath.data.repository

import com.hust.hanpath.data.content.AssetContentSource
import com.hust.hanpath.data.local.WordDao
import com.hust.hanpath.data.local.toEntity
import com.hust.hanpath.data.local.toModel
import com.hust.hanpath.data.prefs.UserPreferencesRepository
import com.hust.hanpath.domain.curriculum.Curriculum
import com.hust.hanpath.domain.model.Word
import com.hust.hanpath.domain.search.SearchQuery
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Kho từ vựng. ViewModel chỉ biết interface này, không biết dữ liệu nằm ở Room hay ở đâu
 * (Repository pattern, Bài 8–9) nên viết test được bằng một bản giả.
 */
interface VocabularyRepository {
    /** Nạp 10.969 từ từ assets vào Room nếu chưa nạp. [onProgress] nhận giá trị 0..1. */
    suspend fun ensureSeeded(onProgress: (Float) -> Unit = {})

    fun levelCounts(): Flow<Map<Int, Int>>
    suspend fun lessonWords(level: Int, lessonIndex: Int): List<Word>
    suspend fun levelWords(level: Int): List<Word>
    fun observeWord(id: String): Flow<Word?>
    suspend fun getWord(id: String): Word?
    suspend fun getWords(ids: List<String>): List<Word>
    suspend fun randomWords(level: Int, count: Int): List<Word>
    fun search(query: SearchQuery, level: Int = 0, limit: Int = 100): Flow<List<Word>>
    /** Từ của một bài giáo trình HSK 1–3, theo thứ tự trong bài. */
    suspend fun unitWords(unit: Int): List<Word>
}

class OfflineVocabularyRepository(
    private val wordDao: WordDao,
    private val assets: AssetContentSource,
    private val preferences: UserPreferencesRepository
) : VocabularyRepository {

    companion object {
        /** Tăng số này khi đổi dữ liệu trong assets để app nạp lại. */
        const val DATA_VERSION = 1
        private const val CHUNK = 500
    }

    override suspend fun ensureSeeded(onProgress: (Float) -> Unit) {
        val prefs = preferences.current()
        if (prefs.seededVersion >= DATA_VERSION && wordDao.count() > 0) {
            onProgress(1f)
            return
        }
        val levels = Curriculum.LEVELS
        levels.forEachIndexed { i, level ->
            val file = assets.levelFileUncached(level)
            // Chuyển đổi 10.969 từ là việc tính toán nặng: đưa sang Dispatchers.Default.
            val entities = withContext(Dispatchers.Default) {
                file.words.mapIndexed { ord, dto -> dto.toEntity(level, ord) }
            }
            entities.chunked(CHUNK).forEach { wordDao.insertAll(it) }
            onProgress((i + 1f) / (levels.size + 1))
        }
        // Từ riêng của giáo trình (id dạng "t1-10") chưa có trong danh sách cấp: lưu với ord = -1.
        assets.unitWords().forEach { (unitKey, unit) ->
            val level = Curriculum.capOf(unitKey.toIntOrNull() ?: 1).level
            val extra = unit.words.filter { it.id.startsWith("t") }.map { it.toEntity(level, -1) }
            if (extra.isNotEmpty()) wordDao.insertAll(extra)
        }
        preferences.setSeededVersion(DATA_VERSION)
        onProgress(1f)
    }

    override fun levelCounts(): Flow<Map<Int, Int>> =
        wordDao.levelCounts().map { list -> list.associate { it.level to it.count } }

    override suspend fun lessonWords(level: Int, lessonIndex: Int): List<Word> =
        wordDao.lessonWords(level, lessonIndex * Curriculum.LESSON_SIZE, Curriculum.LESSON_SIZE)
            .map { it.toModel() }

    override suspend fun levelWords(level: Int): List<Word> =
        wordDao.levelWords(level).map { it.toModel() }

    override fun observeWord(id: String): Flow<Word?> = wordDao.observe(id).map { it?.toModel() }

    override suspend fun getWord(id: String): Word? = wordDao.get(id)?.toModel()

    override suspend fun getWords(ids: List<String>): List<Word> {
        if (ids.isEmpty()) return emptyList()
        // SQLite giới hạn số tham số, nên chia nhỏ danh sách id.
        val byId = ids.distinct().chunked(500)
            .flatMap { wordDao.getByIds(it) }
            .associateBy { it.id }
        return ids.mapNotNull { byId[it]?.toModel() }
    }

    override suspend fun randomWords(level: Int, count: Int): List<Word> =
        wordDao.randomWords(level, count).map { it.toModel() }

    override fun search(query: SearchQuery, level: Int, limit: Int): Flow<List<Word>> {
        if (query.isBlank || (!query.isHanzi && query.pinyinKey.isEmpty() && query.viKey.isEmpty())) {
            return flowOf(emptyList())
        }
        return wordDao.search(
            isHan = query.isHanzi,
            han = query.hanzi,
            py = query.pinyinKey,
            vi = query.viKey,
            raw = if (query.isHanzi) "" else query.raw.lowercase(),
            level = level,
            limit = limit
        ).map { list -> list.map { it.toModel() } }
    }

    override suspend fun unitWords(unit: Int): List<Word> {
        val ids = assets.unitWords()[unit.toString()]?.words?.map { it.id }.orEmpty()
        return getWords(ids)
    }
}
