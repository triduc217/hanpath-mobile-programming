package com.hust.hanpath.domain

import com.hust.hanpath.domain.exam.Explanation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Tách lời giải dài thành ý chính / câu mẫu / nghĩa từng từ (domain/exam/Explanation.kt). */
class ExplanationTest {

    @Test
    fun fullPattern_splitsAllParts() {
        val e = Explanation.parse(
            "Từ đúng: 迟到 (chí dào) — đến muộn. Câu: 立刻走，否则你会迟到。 — lì kè zǒu fǒu zé nǐ huì chí dào. " +
                "Nghĩa từng từ: 立刻: ngay lập tức, lập tức · 走: đi, bước · 迟到: đến muộn."
        )
        assertEquals("Từ đúng: 迟到 (chí dào) — đến muộn.", e.lead)
        assertEquals("立刻走，否则你会迟到。", e.sentence)
        assertEquals("lì kè zǒu fǒu zé nǐ huì chí dào", e.sentencePinyin)
        assertEquals(listOf("立刻", "走", "迟到"), e.glosses.map { it.word })
        assertEquals("ngay lập tức", e.glosses[0].shortMeaning)
        assertEquals("đến muộn", e.glosses[2].meaning)
    }

    @Test
    fun sentenceWithoutLead() {
        val e = Explanation.parse("Câu: 我在学汉字。 — wǒ zài xué hàn zì. Nghĩa từng từ: 我: tôi · 汉字: chữ Hán, Nhật: kanji.")
        assertEquals("", e.lead)
        assertEquals("我在学汉字。", e.sentence)
        assertEquals(2, e.glosses.size)
        assertEquals("chữ Hán, Nhật: kanji", e.glosses[1].meaning)
    }

    @Test
    fun plainText_staysInLead() {
        val e = Explanation.parse("Dòng 4 nói 地铁站在商场旁边.")
        assertEquals("Dòng 4 nói 地铁站在商场旁边.", e.lead)
        assertNull(e.sentence)
        assertEquals(0, e.glosses.size)
    }

    @Test
    fun leadAfter_dropsRepeatedAnswer() {
        val e = Explanation.parse("Từ đúng: 迟到 (chí dào) — đến muộn. Câu: 你会迟到。 — nǐ huì chí dào.")
        assertEquals("(chí dào) — đến muộn.", e.leadAfter("迟到"))
        assertEquals("迟到 (chí dào) — đến muộn.", e.leadAfter(null))
        assertEquals("(nǐ): bạn.", Explanation.parse("你 (nǐ): bạn. Câu: 我是你的男朋友。 — wǒ shì nǐ de nán péng you.").leadAfter("你"))
    }
}
