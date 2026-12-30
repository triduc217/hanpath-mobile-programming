package com.hust.hanpath.domain

import com.hust.hanpath.domain.exam.DialogContext
import com.hust.hanpath.domain.exam.ExamQuestion
import com.hust.hanpath.domain.exam.ExamRound
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Cách chọn câu cho một lượt luyện đề (domain/exam/ExamRound.kt). */
class ExamRoundTest {

    private fun mc(id: String, dialog: DialogContext? = null) = ExamQuestion.MultipleChoice(
        id = id, prompt = "", explain = "", audio = null, stem = id, stemPinyin = null, passage = null,
        script = emptyList(), options = listOf("a", "b"), answer = 0, dialog = dialog
    )

    /** 6 đoạn, mỗi đoạn 4 câu (như HSK 2). Các câu xáo sẵn để chắc hàm tự xếp lại. */
    private val dialogs = (1..6).flatMap { g ->
        (1..4).map { p -> mc("g$g-$p", DialogContext("g$g", "Đoạn $g", "", p, 4)) }
    }.shuffled(Random(1))

    @Test
    fun pick_plainSet_takesTenDistinct() {
        val bank = (1..50).map { mc("q$it") }
        val round = ExamRound.pick(bank, Random(7))
        assertEquals(ExamRound.ROUND_SIZE, round.size)
        assertEquals(round.size, round.map { it.id }.toSet().size)
    }

    @Test
    fun pick_dialogs_keepsWholeGroupsInOrder() {
        repeat(20) { seed ->
            val round = ExamRound.pick(dialogs, Random(seed)).map { it as ExamQuestion.MultipleChoice }
            assertTrue("không vượt quá cỡ lượt", round.size <= ExamRound.ROUND_SIZE)
            // Mỗi đoạn có đủ 4 câu, liền nhau, đúng thứ tự 1..4.
            round.chunked(4).forEach { chunk ->
                assertEquals(1, chunk.map { it.dialog!!.groupId }.toSet().size)
                assertEquals(listOf(1, 2, 3, 4), chunk.map { it.dialog!!.position })
            }
        }
    }

    @Test
    fun pick_bigDialog_stillReturnsOneGroup() {
        val big = (1..12).map { p -> mc("b-$p", DialogContext("b", "", "", p, 12)) }
        assertEquals(12, ExamRound.pick(big, Random(3)).size)
    }

    @Test
    fun mixed_followsListenReadWriteOrder() {
        val sets = listOf(
            "viet" to (1..20).map { mc("v$it") },
            "doc" to (1..20).map { mc("d$it") },
            "nghe" to dialogs,
            "nghe" to (1..20).map { mc("n$it") }
        )
        val items = ExamRound.mixed(sets, Random(5))
        assertEquals(listOf("nghe", "doc", "viet"), items.map { it.skill }.distinct())
        // Phần nghe: một đoạn hội thoại trọn vẹn (4 câu) rồi 2 câu lẻ, theo thứ tự dạng đề trong dữ liệu.
        assertEquals(4 + ExamRound.MIXED_PER_SET, items.count { it.skill == "nghe" })
        assertEquals(ExamRound.MIXED_PER_SET, items.count { it.skill == "doc" })
        assertEquals(ExamRound.MIXED_PER_SET, items.count { it.skill == "viet" })
    }
}
