package com.hust.hanpath.domain.search

import com.hust.hanpath.domain.text.TextUtils

/**
 * Phân tích chuỗi người dùng gõ ở màn Tra cứu.
 * - Có chữ Hán: tìm theo chữ Hán.
 * - Không có: vừa thử như pinyin (bỏ dấu, bỏ số thanh), vừa thử như nghĩa tiếng Việt không dấu.
 */
data class SearchQuery(
    val raw: String,
    val isHanzi: Boolean,
    val hanzi: String,
    val pinyinKey: String,
    val viKey: String
) {
    val isBlank: Boolean get() = raw.isBlank()

    companion object {
        fun parse(input: String): SearchQuery {
            val raw = input.trim()
            val hasHan = TextUtils.containsHan(raw)
            return SearchQuery(
                raw = raw,
                isHanzi = hasHan,
                hanzi = if (hasHan) raw.filter { !it.isWhitespace() } else "",
                pinyinKey = if (hasHan) "" else TextUtils.pinyinKey(raw),
                viKey = if (hasHan) "" else TextUtils.foldVietnamese(raw)
            )
        }
    }
}
