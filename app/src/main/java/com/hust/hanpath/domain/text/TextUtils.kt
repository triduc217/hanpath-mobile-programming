package com.hust.hanpath.domain.text

import java.text.Normalizer

/** Xử lý chữ dùng chung: pinyin không dấu, tiếng Việt không dấu, nhận biết chữ Hán. */
object TextUtils {

    private val toneMap: Map<Char, Char> = buildMap {
        "āáǎà".forEach { put(it, 'a') }
        "ēéěè".forEach { put(it, 'e') }
        "īíǐì".forEach { put(it, 'i') }
        "ōóǒò".forEach { put(it, 'o') }
        "ūúǔù".forEach { put(it, 'u') }
        "ǖǘǚǜü".forEach { put(it, 'v') }
        "ĀÁǍÀ".forEach { put(it, 'a') }
        "ĒÉĚÈ".forEach { put(it, 'e') }
        "ĪÍǏÌ".forEach { put(it, 'i') }
        "ŌÓǑÒ".forEach { put(it, 'o') }
        "ŪÚǓÙ".forEach { put(it, 'u') }
        "ǕǗǙǛÜ".forEach { put(it, 'v') }
    }

    /** "Nǐ hǎo" -> "nihao"; "nü3" -> "nv". Bỏ dấu thanh, số thanh, khoảng trắng và dấu nháy. */
    fun pinyinKey(pinyin: String): String = buildString {
        for (ch in pinyin) {
            val mapped = toneMap[ch]
                ?: Normalizer.normalize(ch.toString(), Normalizer.Form.NFD)[0].lowercaseChar()
            if (mapped in 'a'..'z') append(mapped)
        }
    }

    /** "Tiếng Việt" -> "tieng viet": bỏ dấu, đ -> d, chữ thường. */
    fun foldVietnamese(text: String): String {
        val decomposed = Normalizer.normalize(text, Normalizer.Form.NFD)
        val sb = StringBuilder(decomposed.length)
        for (ch in decomposed) {
            if (Character.getType(ch) == Character.NON_SPACING_MARK.toInt()) continue
            sb.append(
                when (ch) {
                    'đ' -> 'd'
                    'Đ' -> 'd'
                    else -> ch.lowercaseChar()
                }
            )
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }

    fun isHan(codePoint: Int): Boolean =
        Character.UnicodeScript.of(codePoint) == Character.UnicodeScript.HAN

    fun containsHan(text: String): Boolean = text.codePoints().anyMatch { isHan(it) }

    /** Lấy các chữ Hán (không trùng) trong một từ, giữ thứ tự. */
    fun hanChars(text: String): List<String> =
        text.codePoints().toArray()
            .filter { isHan(it) }
            .map { String(Character.toChars(it)) }
            .distinct()

    /**
     * Nghĩa ngắn để làm đáp án trắc nghiệm: bỏ phần giải thích trong ngoặc, lấy ý đầu tiên,
     * dài quá thì cắt bớt (giống shortVi của bản web, thêm xử lý nghĩa bắt đầu bằng ngoặc).
     */
    fun shortMeaning(meaning: String): String {
        val noParen = meaning.replace(Regex("[(（][^)）]*[)）]"), " ")
        val first = noParen.split(';', '；')
            .map { it.trim().trimEnd(',', ' ').trim() }
            .firstOrNull { it.isNotEmpty() && it != "~" }
        // Nghĩa chỉ toàn phần trong ngoặc, ví dụ "(trợ từ chỉ hành động đã hoàn thành); (…)": lấy ý đầu, bỏ ngoặc.
        val result = first ?: meaning.split(';', '；').first().filterNot { it in "()（）" }.trim()
        return if (result.length > MAX_SHORT) result.take(MAX_SHORT - 1).trimEnd() + "…" else result
    }

    private const val MAX_SHORT = 48

    /** So sánh câu trả lời gõ tay: bỏ khoảng trắng và dấu câu Trung/Việt. */
    fun normalizeAnswer(text: String): String =
        text.filterNot { it.isWhitespace() || it in PUNCTUATION }.lowercase()

    private const val PUNCTUATION = "。，、！？：；“”‘’（）《》…—.,!?:;\"'()-"

    /** Tên file âm thanh an toàn: mỗi chữ thành mã hex, ví dụ 你好 -> "4f60_597d". */
    fun audioKey(text: String): String =
        text.codePoints().toArray().joinToString("_") { Integer.toHexString(it) }
}


/**
 * Cấu tạo chữ dễ đọc cho người học (audit 1.6): bỏ các ký hiệu mô tả bố cục (U+2FF0–U+2FFF, vd. ⿰ ⿱),
 * vốn khó hiểu và nhiều máy không có phông để hiện, rồi nối các bộ phận bằng " + ".
 * "⿱⺍⿱冖子" → "⺍ + 冖 + 子". Còn ít hơn hai bộ phận thì trả về chuỗi rỗng (không có gì để tách).
 */
fun readableDecomposition(raw: String): String {
    val parts = raw.codePoints().toArray()
        .filter { it !in 0x2FF0..0x2FFF && it != '?'.code && it != 0xFF1F && !Character.isWhitespace(it) }
        .map { String(Character.toChars(it)) }
    return if (parts.size < 2) "" else parts.joinToString(" + ")
}
