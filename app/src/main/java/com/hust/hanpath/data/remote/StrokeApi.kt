package com.hust.hanpath.data.remote

import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path

/**
 * Dữ liệu thứ tự nét của một chữ Hán, từ bộ hanzi-writer-data (giấy phép Arphic Public License,
 * dữ liệu gốc của dự án Make Me a Hanzi). Bản web HanPath cũng dùng bộ dữ liệu này.
 */
@JsonClass(generateAdapter = true)
data class StrokeDataDto(
    /** Mỗi nét là một đường SVG khép kín (viền của nét). */
    val strokes: List<String>,
    /** Đường giữa của từng nét: danh sách điểm [x, y]. */
    val medians: List<List<List<Int>>> = emptyList(),
    val radStrokes: List<Int>? = null
)

/** Retrofit biến API HTTP thành interface Kotlin (Bài 8). */
interface StrokeApiService {
    /** GET https://cdn.jsdelivr.net/npm/hanzi-writer-data@2.0.1/我.json */
    @GET("{char}.json")
    suspend fun getStrokes(@Path("char") char: String): StrokeDataDto

    companion object {
        const val BASE_URL = "https://cdn.jsdelivr.net/npm/hanzi-writer-data@2.0.1/"
    }
}
