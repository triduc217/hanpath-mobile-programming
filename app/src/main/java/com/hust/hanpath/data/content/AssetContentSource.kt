package com.hust.hanpath.data.content

import android.content.res.AssetManager
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.buffer
import okio.source
import java.lang.reflect.Type

/**
 * Nguồn dữ liệu đọc file JSON đóng gói trong APK (thư mục assets/data).
 * Đọc trên Dispatchers.IO (Bài 8) và giữ lại kết quả trong bộ nhớ để không phải parse lại.
 */
class AssetContentSource(
    private val assets: AssetManager,
    private val moshi: Moshi,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val cache = HashMap<String, Any>()
    private val mutex = Mutex()

    @Suppress("UNCHECKED_CAST")
    private suspend fun <T : Any> load(path: String, type: Type): T = mutex.withLock {
        cache[path]?.let { return@withLock it as T }
        val value: T = withContext(ioDispatcher) {
            val adapter: JsonAdapter<T> = moshi.adapter(type)
            assets.open(path).source().buffer().use { src ->
                adapter.fromJson(src) ?: error("File rỗng: $path")
            }
        }
        cache[path] = value
        value
    }

    /** Đọc file nhưng không giữ trong bộ nhớ (dùng khi nạp từ vựng vào Room một lần). */
    suspend fun levelFileUncached(level: Int): LevelFileDto = withContext(ioDispatcher) {
        val adapter = moshi.adapter(LevelFileDto::class.java)
        assets.open("data/hsk$level.json").source().buffer().use { adapter.fromJson(it)!! }
    }

    suspend fun grammar(level: Int): List<GrammarDto> =
        load<LevelFileDto>("data/hsk$level.json", LevelFileDto::class.java).grammar

    /** Mã từ → tên ảnh minh hoạ trong assets/vocab (bản 1.7). */
    suspend fun vocabImages(): Map<String, String> = load(
        "data/vocab-images.json",
        Types.newParameterizedType(Map::class.java, String::class.java, String::class.java)
    )

    suspend fun grammarVi(): GrammarViDto = load("data/grammar-vi.json", GrammarViDto::class.java)

    suspend fun sentences(level: Int): Map<String, List<SentenceDto>> = load(
        "data/sentences$level.json",
        Types.newParameterizedType(
            Map::class.java, String::class.java,
            Types.newParameterizedType(List::class.java, SentenceDto::class.java)
        )
    )

    suspend fun readings(): List<ReadingDto> = load(
        "data/readings.json",
        Types.newParameterizedType(List::class.java, ReadingDto::class.java)
    )

    suspend fun units(): List<UnitDto> = load(
        "data/giaotrinh.json",
        Types.newParameterizedType(List::class.java, UnitDto::class.java)
    )

    suspend fun grammarSlides(): Map<String, List<GrammarSlideDto>> = load(
        "data/giang.json",
        Types.newParameterizedType(
            Map::class.java, String::class.java,
            Types.newParameterizedType(List::class.java, GrammarSlideDto::class.java)
        )
    )

    suspend fun answerKeys(): Map<String, Map<String, AnswerKeyDto>> = load(
        "data/dapan.json",
        Types.newParameterizedType(
            Map::class.java, String::class.java,
            Types.newParameterizedType(
                Map::class.java, String::class.java, AnswerKeyDto::class.java
            )
        )
    )

    suspend fun unitWords(): Map<String, UnitWordsDto> = load(
        "data/unitwords.json",
        Types.newParameterizedType(Map::class.java, String::class.java, UnitWordsDto::class.java)
    )

    suspend fun examIndex(): ExamIndexDto = load("data/luyende.json", ExamIndexDto::class.java)

    suspend fun examSets(level: Int): Map<String, List<ExamQuestionDto>> = load(
        "data/luyende-$level.json",
        Types.newParameterizedType(
            Map::class.java, String::class.java,
            Types.newParameterizedType(List::class.java, ExamQuestionDto::class.java)
        )
    )

    /** Có file âm thanh người thật cho từ này không (đóng gói sẵn cho HSK 1–2). */
    fun hasAudio(fileName: String): Boolean = audioFiles.contains(fileName)

    private val audioFiles: Set<String> by lazy {
        runCatching { assets.list("audio")?.toSet() }.getOrNull() ?: emptySet()
    }
}
