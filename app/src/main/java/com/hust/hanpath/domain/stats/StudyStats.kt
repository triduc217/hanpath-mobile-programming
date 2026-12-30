package com.hust.hanpath.domain.stats

import com.hust.hanpath.domain.srs.SrsEngine

/** Ngày học được lưu dưới dạng "chỉ số ngày" theo giờ máy (không cần java.time nên chạy từ API 24). */
object StudyStats {

    fun dayIndex(epochMillis: Long, utcOffsetMillis: Int): Long =
        Math.floorDiv(epochMillis + utcOffsetMillis, SrsEngine.DAY_MS)

    /**
     * Chuỗi ngày học liên tiếp. Nếu hôm nay chưa học thì vẫn tính chuỗi tới hôm qua
     * (người dùng còn cả ngày để giữ chuỗi).
     */
    fun streak(studiedDays: Set<Long>, today: Long): Int {
        var day = if (today in studiedDays) today else today - 1
        var count = 0
        while (day in studiedDays) {
            count++
            day--
        }
        return count
    }

    /** Số lượt ôn của [n] ngày gần nhất, ngày cũ nhất đứng đầu; ngày không học = 0. */
    fun lastNDays(reviewsByDay: Map<Long, Int>, today: Long, n: Int): List<Pair<Long, Int>> =
        (n - 1 downTo 0).map { back ->
            val day = today - back
            day to (reviewsByDay[day] ?: 0)
        }

    /**
     * Vị trí "từ của hôm nay" trong danh sách [size] từ: cố định trong ngày, đổi sang ngày khác,
     * và nhảy cách quãng (bước 37) để hai ngày liền nhau không ra hai từ cạnh nhau trong danh sách.
     */
    fun wordOfDayIndex(day: Long, size: Int): Int =
        if (size <= 0) 0 else Math.floorMod(day * 37L, size.toLong()).toInt()

    /** Thứ trong tuần của một chỉ số ngày: 0 = Chủ nhật … 6 = Thứ Bảy (1/1/1970 là thứ Năm). */
    fun dayOfWeek(day: Long): Int = Math.floorMod(day + 4, 7L).toInt()
}
