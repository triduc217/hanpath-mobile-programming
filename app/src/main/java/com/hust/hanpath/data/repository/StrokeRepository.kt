package com.hust.hanpath.data.repository

import com.hust.hanpath.data.local.StrokeCacheEntity
import com.hust.hanpath.data.local.StrokeDao
import com.hust.hanpath.data.remote.StrokeApiService
import com.hust.hanpath.data.remote.StrokeDataDto
import com.hust.hanpath.domain.stroke.CharStrokes
import com.hust.hanpath.domain.stroke.SvgPathParser
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Thứ tự nét chữ Hán: đọc bộ nhớ đệm trong Room trước, chưa có thì gọi mạng bằng Retrofit
 * rồi lưu lại (offline-first). Repository quyết định dùng nguồn nào, ViewModel không cần biết (Bài 8).
 */
interface StrokeRepository {
    suspend fun strokes(char: String): CharStrokes
}

class CachedStrokeRepository(
    private val api: StrokeApiService,
    private val dao: StrokeDao,
    moshi: Moshi,
    private val clock: Clock = Clock.System
) : StrokeRepository {
    private val adapter = moshi.adapter(StrokeDataDto::class.java)

    override suspend fun strokes(char: String): CharStrokes {
        val cached = dao.get(char)?.let { runCatching { adapter.fromJson(it.json) }.getOrNull() }
        val dto = cached ?: api.getStrokes(char).also { fresh ->
            dao.insert(StrokeCacheEntity(char, adapter.toJson(fresh), clock.now()))
        }
        // Đọc path SVG là việc tính toán: chạy trên Dispatchers.Default.
        return withContext(Dispatchers.Default) {
            CharStrokes(
                char = char,
                strokes = dto.strokes.map { SvgPathParser.parse(it) },
                medians = dto.medians.map { SvgPathParser.parseMedian(it) }
            )
        }
    }
}
