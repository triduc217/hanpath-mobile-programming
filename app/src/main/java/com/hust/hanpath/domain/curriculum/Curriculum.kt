package com.hust.hanpath.domain.curriculum

import kotlin.math.ceil

/** Một cấp trong lộ trình HSK 1–3: gồm những bài giáo trình nào. */
data class Cap(val level: Int, val units: List<Int>, val goal: String, val topics: String)

/** Giới thiệu từng bài giáo trình (soạn tay, chuyển từ lib/levels.ts). */
data class UnitInfo(
    val chuDe: String,
    val gioiThieu: String,
    val mucTieu: List<String>,
    val luuY: List<String>
)

/** Các bước của một bài giáo trình (tên và gợi ý từng bước nằm trong strings.xml). */
enum class UnitStep { VOCAB, GRAMMAR, PRACTICE, TEST }

/** Luật của lộ trình: hàm thuần, dễ test. */
object Curriculum {
    /** Điểm tối thiểu của bài kiểm tra để mở bài sau. */
    const val PASS = 0.8
    /** Mỗi bài từ vựng theo cấp có 15 từ. */
    const val LESSON_SIZE = 15
    /** Số câu của bài kiểm tra chặng. */
    const val TEST_SIZE = 20
    val LEVELS = listOf(1, 2, 3, 4, 5, 6, 7)

    fun lessonCount(totalWords: Int): Int = ceil(totalWords / LESSON_SIZE.toDouble()).toInt()

    /** Vị trí (offset, số từ) của bài thứ [index] (bắt đầu từ 0). */
    fun lessonRange(index: Int, totalWords: Int): IntRange {
        val start = index * LESSON_SIZE
        val end = minOf(start + LESSON_SIZE, totalWords)
        return start until end
    }

    fun isPassed(bestScore: Double?): Boolean = (bestScore ?: 0.0) >= PASS

    /** Bài 1 luôn mở; bài n mở khi bài n-1 đã đạt. */
    fun isUnitUnlocked(unit: Int, bestScores: Map<Int, Double>): Boolean =
        unit <= 1 || isPassed(bestScores[unit - 1])

    /** Bài giáo trình tiếp theo nên học: bài đầu tiên chưa đạt (null nếu đã xong hết). */
    fun nextUnit(bestScores: Map<Int, Double>): Int? =
        UNITS.firstOrNull { !isPassed(bestScores[it]) }

    fun capOf(unit: Int): Cap = CAPS.firstOrNull { unit in it.units } ?: CAPS.last()

    val CAPS = listOf(
        Cap(1, listOf(1, 2, 3, 4), "Giao tiếp cơ bản: chào hỏi, giới thiệu bản thân và gia đình, số đếm, tiền, giờ giấc, sở thích.", "Lượng từ · 吗/呢 · câu hỏi 还是 · 在/给/跟 · 想/要/能/会"),
        Cap(2, listOf(5, 6), "Hỏi đường, nói về sức khoẻ, mua sắm, thời tiết, món ăn và so sánh.", "往/离 · 让/叫/请 · 有点儿/一点儿 · bổ ngữ 得 · 比/没有/一样 · 了"),
        Cap(3, listOf(7, 8, 9), "Du lịch, thuê nhà, kể trải nghiệm, xử lý sự cố: nói câu dài hơn, nối ý mạch lạc.", "Lặp động từ · 就 · 虽然…但是 · 过 · bổ ngữ · 把 · 被 · 着")
    )

    val UNITS: List<Int> = CAPS.flatMap { it.units }

    /** Mục tiêu của các cấp tự học (chưa có bài giảng soạn riêng). */
    val SELF_STUDY = mapOf(
        4 to "Trung cấp, bậc 4: nói và viết được về học tập, công việc, đời sống; đọc hiểu đoạn văn ngắn.",
        5 to "Trung cấp, bậc 5: trình bày ý kiến, thảo luận chủ đề quen thuộc; đọc hiểu bài viết phổ thông.",
        6 to "Trung cấp, bậc 6: diễn đạt mạch lạc, có lập luận; đọc hiểu văn bản dài.",
        7 to "Cao cấp, bậc 7–9: dùng tiếng Trung trong học thuật và công việc chuyên môn."
    )

    val UNIT_INFO: Map<Int, UnitInfo> = mapOf(
        1 to UnitInfo(
            "Làm quen, chào hỏi, gia đình",
            "Bài đầu tiên giúp bạn mở lời bằng tiếng Trung: chào hỏi, hỏi tên, quốc tịch, nghề nghiệp, gia đình có mấy người, và đếm số từ 0 đến 99.",
            listOf("Chào hỏi đúng đối tượng và thời điểm (你好, 老师好, 早上好…)", "Hỏi và trả lời tên, quốc tịch, nghề nghiệp với 什么, 谁, 哪", "Dùng lượng từ 个, 本, 支, 张 khi đếm đồ vật", "Hỏi số lượng bằng 几 và 多少, đếm số đến 99"),
            listOf("Giữa số và danh từ luôn có lượng từ: 三本书, không nói 三书.", "几 dùng cho số nhỏ (dưới 10), 多少 dùng cho số lớn hoặc chưa biết.", "Câu hỏi có 吗 thì không dùng thêm 什么/谁.")
        ),
        2 to UnitInfo(
            "Thời gian, nơi ở, sinh hoạt hằng ngày",
            "Bài 2 dạy cách nói ngày tháng, giờ giấc và vị trí. Bạn sẽ kể được một ngày của mình và tả nhà ở, khu phố bằng phương vị từ.",
            listOf("Nói ngày, tháng, năm, thứ và giờ theo thứ tự lớn → nhỏ", "Dùng 很, 不, 最, 太…了, 有点 để nói mức độ", "Tả vị trí bằng 上面, 里面, 旁边, 对面…", "Dùng câu tồn hiện: Nơi chốn + 有 + vật"),
            listOf("Tiếng Trung nói thời gian từ lớn đến nhỏ, ngược với tiếng Việt.", "Thời gian đứng trước động từ: 我七点起床, không nói 我起床七点.", "Thứ 2 = 星期一 (lệch 1 so với tiếng Việt).")
        ),
        3 to UnitInfo(
            "Mua sắm, tiền bạc, đi lại",
            "Bài 3 giúp bạn đi chợ bằng tiếng Trung: hỏi giá, mặc cả, nói số tiền lớn, và hỏi đối phương đi làm, đi học bằng phương tiện gì.",
            listOf("Hỏi lựa chọn với 还是 và câu chính phản (有没有, 要不要)", "Nói giá tiền: 块/毛/分, 万, 亿", "Dùng câu liên động: 坐公共汽车上班, 去银行换钱", "Hỏi và nói chiều cao, cân nặng với 有 + số đo"),
            listOf("Câu hỏi 还是 và câu chính phản không thêm 吗 ở cuối.", "10.000 = 一万; 40.000 là 四万, không phải 四十千.", "Trước lượng từ dùng 两, không dùng 二: 两杯咖啡.")
        ),
        4 to UnitInfo(
            "Kỹ năng, mong muốn, sở thích",
            "Bài 4 tập trung vào giới từ và trợ động từ: làm gì với ai, ở đâu; muốn, cần, biết, có thể làm gì.",
            listOf("Dùng 在, 给, 跟, 对 để nói nơi chốn và đối tượng", "Phân biệt 想, 要, 能, 会, 可以, 可能", "Nói khoảng thời gian, khoảng cách với 从…到…", "Nói việc đang làm với 在…呢"),
            listOf("Giới từ + nơi chốn đặt trước động từ: 我在家吃饭.", "会 = biết (do học mà có); 能 = đủ khả năng; 可以 = được phép.", "要 mạnh hơn 想: 想 là mong muốn, 要 là quyết định / cần.")
        ),
        5 to UnitInfo(
            "Chỉ đường, sức khoẻ, mua quần áo",
            "Bài 5 giúp bạn hỏi và chỉ đường, kể tình hình sức khoẻ, đi mua quần áo: chọn size, màu sắc, nhờ người khác làm giúp.",
            listOf("Chỉ đường với 往 và nói khoảng cách với 离", "Nhờ, bảo ai làm gì bằng 请, 叫, 让", "Dùng đoản ngữ 的: 红的, 爸爸的", "Phân biệt 有点儿 và 一点儿"),
            listOf("有点儿 đứng trước tính từ, mang ý chê: 有点儿贵. 一点儿 đứng sau tính từ: 便宜一点儿.", "A 离 B + xa/gần: 我家离学校很近.", "Câu kiêm ngữ: người được nhờ vừa là tân ngữ của 让, vừa là chủ ngữ của việc sau.")
        ),
        6 to UnitInfo(
            "Năng lực, thời tiết, ẩm thực, du lịch",
            "Bài 6 là bài ngữ pháp quan trọng của HSK 2: bổ ngữ 得, so sánh hơn – kém – bằng, và hai cách dùng của 了.",
            listOf("Đánh giá hành động bằng bổ ngữ mức độ: 说得很流利", "So sánh với 比, 没有…那么, 跟…一样", "Phân biệt 了 ngữ khí và 了 động thái", "Kể về thời tiết, món ăn quê hương, kế hoạch du lịch"),
            listOf("Câu có 比 không dùng 很/非常: 我比他高.", "Có tân ngữ thì lặp động từ: 他说汉语说得很好.", "Đã dùng 没(有) thì không thêm 了: 我没吃饭.")
        ),
        7 to UnitInfo(
            "Mua sắm, thuê nhà, ăn ngoài",
            "Bài 7 giúp bạn nói câu dài và mạch lạc hơn: nối ý bằng 虽然…但是, nhấn mạnh với 就, phân biệt 又/再, và nói một việc kéo dài bao lâu.",
            listOf("Lặp động từ để nói nhẹ nhàng: 看看, 问了问", "Dùng 就 (sớm, ngay, chính là, chỉ)", "Nối hai vế đối lập với 虽然…但是", "Nói thời lượng: 等了十分钟, 学了两年了"),
            listOf("又 dùng cho việc đã lặp lại; 再 cho việc sẽ lặp lại.", "Tân ngữ chỉ người đứng trước thời lượng: 等了你十分钟.", "虽然 và 但是 thường đi thành cặp.")
        ),
        8 to UnitInfo(
            "Du lịch, trải nghiệm, đi lại",
            "Bài 8 giúp bạn kể về những gì mình đã trải qua: đã từng đi đâu, làm xong việc gì, đi vào đi ra thế nào. Đây là bài mở đầu cho hệ thống bổ ngữ của HSK 3.",
            listOf("Nói về trải nghiệm với 过: 我去过北京", "Nói kết quả của hành động: 做完, 找到, 听懂, 写错", "Tả hướng di chuyển với 来/去 và 进来, 出去, 站起来", "Hỏi khi nào, ở đâu, bằng cách nào với 是……的", "Báo việc sắp xảy ra với 快要/就要……了"),
            listOf("Phủ định của 过 và bổ ngữ kết quả dùng 没: 没去过, 没听懂.", "来 hay 去 tuỳ chỗ người nói đang đứng: 进来 khác 进去.", "是……的 chỉ dùng cho việc đã xảy ra và không đi với 了.")
        ),
        9 to UnitInfo(
            "Nhà cửa, đồ đạc, sự cố",
            "Bài 9 dạy bạn nói về việc xử lý đồ vật và những chuyện không may. Câu chữ 把 và câu chữ 被 là hai mẫu câu quan trọng nhất của HSK 3.",
            listOf("Dùng câu chữ 把: 把门关上", "Dùng câu chữ 被: 被弄坏了", "Nói làm nổi hay không: 听得懂, 看不见, 去不了", "Tả trạng thái với 着: 门开着", "Dùng 越来越 và 除了…以外"),
            listOf("Phải nói 把书放在桌子上, không nói 放书在桌子上.", "不 và 没 đứng trước 把 và 被.", "听不懂 (không hiểu nổi) khác 没听懂 (đã nghe mà không hiểu).")
        )
    )
}
