package com.hust.hanpath.domain.exam

/**
 * Lời giải của một câu luyện đề, tách thành phần để hiển thị gọn thay vì một khối chữ dài.
 *
 * Dữ liệu viết theo mẫu: "<ý chính>. Câu: <chữ Hán> — <pinyin>. Nghĩa từng từ: <từ>: <nghĩa> · <từ>: <nghĩa>."
 * Mỗi phần đều có thể vắng; câu không theo mẫu thì cả lời giải nằm ở [lead].
 */
data class Explanation(
    val lead: String,
    val sentence: String? = null,
    val sentencePinyin: String? = null,
    val glosses: List<Gloss> = emptyList()
) {
    data class Gloss(val word: String, val meaning: String) {
        /** Nghĩa đầu tiên (trước dấu phẩy, chấm phẩy), đủ ngắn để đặt trong một ô nhỏ. */
        val shortMeaning: String get() = meaning.split(", ", "; ").first().trim()
    }

    /**
     * Ý chính, bỏ nhãn "Từ đúng:" và (nếu truyền [answer]) bỏ đáp án đứng đầu, vì dòng phía trên
     * đã ghi đáp án. Ví dụ "Từ đúng: 迟到 (chí dào) — đến muộn." → "(chí dào) — đến muộn.".
     */
    fun leadAfter(answer: String?): String {
        val text = lead.removePrefix("Từ đúng:").trim()
        return if (!answer.isNullOrBlank() && text.startsWith(answer)) text.removePrefix(answer).trim() else text
    }

    companion object {
        private const val SENTENCE = "Câu: "
        private const val GLOSSES = "Nghĩa từng từ:"

        fun parse(text: String): Explanation {
            val glossAt = text.indexOf(GLOSSES)
            val head = (if (glossAt >= 0) text.substring(0, glossAt) else text).trim()
            val glosses = if (glossAt < 0) emptyList() else text.substring(glossAt + GLOSSES.length)
                .trim().removeSuffix(".")
                .split(" · ")
                .mapNotNull { part ->
                    val colon = part.indexOf(": ")
                    if (colon <= 0) null else Gloss(part.substring(0, colon).trim(), part.substring(colon + 2).trim())
                }

            val sentenceAt = head.indexOf(SENTENCE)
            if (sentenceAt < 0) return Explanation(lead = head, glosses = glosses)
            val lead = head.substring(0, sentenceAt).trim()
            val body = head.substring(sentenceAt + SENTENCE.length).trim()
            val dash = body.indexOf(" — ")
            return if (dash < 0) {
                Explanation(lead, sentence = body, glosses = glosses)
            } else {
                Explanation(
                    lead = lead,
                    sentence = body.substring(0, dash).trim(),
                    sentencePinyin = body.substring(dash + 3).trim().removeSuffix(".").trim(),
                    glosses = glosses
                )
            }
        }
    }
}
