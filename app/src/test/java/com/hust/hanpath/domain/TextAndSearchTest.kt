package com.hust.hanpath.domain

import com.hust.hanpath.domain.search.SearchQuery
import com.hust.hanpath.domain.text.TextUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import com.hust.hanpath.domain.text.readableDecomposition
import org.junit.Test

class TextAndSearchTest {

    @Test
    fun pinyinKey_removesTonesSpacesAndNumbers() {
        assertEquals("nihao", TextUtils.pinyinKey("Nǐ hǎo"))
        assertEquals("nihao", TextUtils.pinyinKey("ni3 hao3"))
        assertEquals("nv", TextUtils.pinyinKey("nǚ"))
        assertEquals("xian", TextUtils.pinyinKey("Xī'ān"))
    }

    @Test
    fun foldVietnamese_removesDiacritics() {
        assertEquals("tieng viet", TextUtils.foldVietnamese("Tiếng  Việt"))
        assertEquals("di duong", TextUtils.foldVietnamese("Đi đường"))
    }

    @Test
    fun hanDetection() {
        assertTrue(TextUtils.containsHan("我是学生"))
        assertFalse(TextUtils.containsHan("wo shi"))
        assertEquals(listOf("你", "好"), TextUtils.hanChars("你好，你"))
    }

    @Test
    fun shortMeaning_takesFirstSense() {
        assertEquals("của", TextUtils.shortMeaning("của; ~(hậu tố sở hữu)"))
        assertEquals("trở về", TextUtils.shortMeaning("trở về (về nhà)"))
        assertEquals("tốt", TextUtils.shortMeaning("tốt"))
        assertEquals("thì", TextUtils.shortMeaning("(sau một mệnh đề giả định) thì; ngay khi"))
        assertTrue(TextUtils.shortMeaning("a".repeat(100)).length <= 48)
        assertEquals("trợ từ hoàn thành", TextUtils.shortMeaning("(trợ từ hoàn thành); (trợ từ ngữ khí)"))
    }

    @Test
    fun normalizeAnswer_ignoresPunctuationAndSpaces() {
        assertEquals("我是学生", TextUtils.normalizeAnswer(" 我 是学生。"))
    }

    @Test
    fun audioKey_isHexPerCodePoint() {
        assertEquals("4f60_597d", TextUtils.audioKey("你好"))
    }

    @Test
    fun searchQuery_hanziVsLatin() {
        val han = SearchQuery.parse(" 学 生 ")
        assertTrue(han.isHanzi)
        assertEquals("学生", han.hanzi)

        val latin = SearchQuery.parse("Xuésheng")
        assertFalse(latin.isHanzi)
        assertEquals("xuesheng", latin.pinyinKey)
        assertEquals("xuesheng", latin.viKey)

        val vi = SearchQuery.parse("học sinh")
        assertEquals("hocsinh", vi.pinyinKey)
        assertEquals("hoc sinh", vi.viKey)
    }

    @Test
    fun readableDecomposition_dropsLayoutSymbols() {
        assertEquals("⺍ + 冖 + 子", readableDecomposition("⿱⺍⿱冖子"))
        assertEquals("白 + 勺", readableDecomposition("⿰白勺"))
        // Chỉ còn một bộ phận (hoặc chưa rõ "？") thì không có gì để tách.
        assertEquals("", readableDecomposition("⿱乛？"))
        assertEquals("", readableDecomposition(""))
    }
}
