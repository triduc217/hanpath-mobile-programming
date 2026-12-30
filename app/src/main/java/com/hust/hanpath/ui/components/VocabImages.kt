package com.hust.hanpath.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hust.hanpath.ui.theme.HanPathShapes
import com.hust.hanpath.ui.theme.HanPathTheme
import org.json.JSONObject

/**
 * Ảnh minh hoạ từ vựng (bản 1.7): 316 hình của OpenMoji (CC BY-SA 4.0, https://openmoji.org),
 * ghép với 538 từ HSK theo nghĩa tiếng Anh rồi soát tay; danh sách ghép ở assets/data/vocab-images.json,
 * ảnh WebP 256px ở assets/vocab/. Chỉ từ cụ thể (con vật, đồ ăn, đồ vật, nơi chốn, số…) mới có ảnh;
 * từ trừu tượng (trợ từ, phó từ…) để trống thay vì gán hình sai nghĩa.
 *
 * Đọc thẳng từ assets (không cần mạng), giữ tối đa 64 ảnh đã giải mã trong bộ nhớ.
 */
object VocabImageStore {
    @Volatile private var map: Map<String, String>? = null
    private val cache = LruCache<String, ImageBitmap>(64)

    fun map(context: Context): Map<String, String> = map ?: synchronized(this) {
        map ?: load(context).also { map = it }
    }

    fun hasImage(context: Context, wordId: String): Boolean = wordId in map(context)

    fun bitmap(context: Context, wordId: String): ImageBitmap? {
        val hex = map(context)[wordId] ?: return null
        cache.get(hex)?.let { return it }
        return runCatching {
            context.assets.open("vocab/$hex.webp").use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
        }.getOrNull()?.also { cache.put(hex, it) }
    }

    private fun load(context: Context): Map<String, String> = runCatching {
        val json = context.assets.open("data/vocab-images.json").bufferedReader().use { it.readText() }
        val o = JSONObject(json)
        o.keys().asSequence().associateWith { o.getString(it) }
    }.getOrDefault(emptyMap())
}

/** Ảnh của từ [wordId], hoặc null khi từ đó không có ảnh. */
@Composable
fun rememberVocabImage(wordId: String): ImageBitmap? {
    val context = LocalContext.current
    return remember(wordId) { VocabImageStore.bitmap(context, wordId) }
}

/**
 * Ảnh minh hoạ trong ô bo góc nền nhạt. Từ không có ảnh thì không vẽ gì (không chừa chỗ trống).
 * Ảnh chỉ để trang trí kèm chữ nên không đọc cho TalkBack (nghĩa đã có ở chữ bên cạnh).
 */
@Composable
fun VocabImage(
    wordId: String,
    size: Dp,
    modifier: Modifier = Modifier,
    framed: Boolean = true,
    /** Trong danh sách: từ không có ảnh vẫn chừa chỗ để chữ Hán các dòng thẳng hàng. */
    reserveSpace: Boolean = false
) {
    val bitmap = rememberVocabImage(wordId)
    if (bitmap == null) {
        if (reserveSpace) Spacer(modifier.size(size))
        return
    }
    if (framed) {
        Box(
            modifier.size(size).clip(HanPathShapes.control).background(HanPathTheme.colors.highlightSoft),
            contentAlignment = Alignment.Center
        ) {
            Image(bitmap, contentDescription = null, modifier = Modifier.size(size * 0.82f))
        }
    } else {
        Image(bitmap, contentDescription = null, modifier = modifier.size(size))
    }
}

/** Cỡ ảnh dùng trong app (không đặt cỡ tuỳ ý). */
object VocabImageSize {
    val ROW = 44.dp
    val CARD = 104.dp
    val QUESTION = 132.dp
}
