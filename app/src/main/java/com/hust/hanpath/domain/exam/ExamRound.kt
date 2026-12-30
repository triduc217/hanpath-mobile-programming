package com.hust.hanpath.domain.exam

import kotlin.random.Random

/** Một câu trong lượt làm bài, kèm phần thi (nghe / doc / viet) mà nó thuộc về. */
data class RoundItem(val skill: String, val question: ExamQuestion)

/**
 * Chọn câu cho một lượt luyện đề. Hàm thuần (không Android) nên kiểm thử bằng JUnit được.
 *
 * - Dạng thường: xáo ngân hàng câu, lấy [ROUND_SIZE] câu.
 * - Dạng hội thoại: nhiều câu hỏi dùng chung một đoạn nghe. Chọn trọn từng đoạn, giữ đúng thứ tự câu hỏi
 *   trong đoạn, để người học nghe một lần rồi trả lời liền mạch (không bị cắt vụn, không nghe lại đoạn cũ ở giữa lượt).
 * - Đề tổng hợp: đi theo thứ tự đề HSK thật (Nghe → Đọc → Viết), mỗi dạng vài câu, dạng hội thoại lấy một đoạn.
 */
object ExamRound {
    const val ROUND_SIZE = 10
    const val MIXED_KEY = "tong-hop"
    const val MIXED_PER_SET = 2

    /** Thứ tự phần thi trong đề HSK: 听力 → 阅读 → 书写. */
    val SKILL_ORDER = listOf("nghe", "doc", "viet")

    fun pick(questions: List<ExamQuestion>, random: Random, size: Int = ROUND_SIZE): List<ExamQuestion> {
        val hasDialogs = questions.any { (it as? ExamQuestion.MultipleChoice)?.dialog != null }
        if (!hasDialogs) return questions.shuffled(random).take(size)

        val groups = dialogGroups(questions).shuffled(random)
        val out = mutableListOf<ExamQuestion>()
        for (group in groups) {
            // Luôn lấy ít nhất một đoạn; sau đó chỉ thêm đoạn nào còn vừa trong lượt.
            if (out.isNotEmpty() && out.size + group.size > size) continue
            out += group
        }
        return out
    }

    /**
     * Đề tổng hợp. [sets] là danh sách (kỹ năng, ngân hàng câu) theo thứ tự trong dữ liệu;
     * kết quả được xếp lại theo [SKILL_ORDER], giữ thứ tự dạng đề trong cùng phần.
     */
    fun mixed(sets: List<Pair<String, List<ExamQuestion>>>, random: Random): List<RoundItem> =
        sets.withIndex()
            .sortedWith(compareBy({ SKILL_ORDER.indexOf(it.value.first).let { i -> if (i < 0) SKILL_ORDER.size else i } }, { it.index }))
            .flatMap { (_, entry) ->
                val (skill, questions) = entry
                val hasDialogs = questions.any { (it as? ExamQuestion.MultipleChoice)?.dialog != null }
                val chosen = if (hasDialogs) dialogGroups(questions).shuffled(random).firstOrNull().orEmpty()
                else questions.shuffled(random).take(MIXED_PER_SET)
                chosen.map { RoundItem(skill, it) }
            }

    /** Gom câu theo đoạn hội thoại, mỗi đoạn xếp theo vị trí câu hỏi. Câu lẻ (không thuộc đoạn nào) thành nhóm riêng. */
    internal fun dialogGroups(questions: List<ExamQuestion>): List<List<ExamQuestion>> =
        questions.groupBy { (it as? ExamQuestion.MultipleChoice)?.dialog?.groupId ?: it.id }
            .values
            .map { group -> group.sortedBy { (it as? ExamQuestion.MultipleChoice)?.dialog?.position ?: 0 } }
}
