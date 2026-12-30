package com.hust.hanpath.data.remote

import java.net.URLEncoder

/**
 * Ảnh động thứ tự nét của Wikimedia Commons Stroke Order Project (giấy phép Creative Commons).
 * Mỗi chữ có một file tên dạng "学-order.gif"; trang Special:FilePath chuyển hướng tới file gốc.
 * Không phải chữ nào cũng có ảnh, nên giao diện phải xử lý trường hợp tải lỗi.
 */
object StrokeImages {
    private const val FILE_PATH = "https://commons.wikimedia.org/wiki/Special:FilePath/"

    /** Trang giới thiệu dự án, để ghi nguồn ảnh. */
    const val PROJECT_URL = "https://commons.wikimedia.org/wiki/Commons:Stroke_Order_Project"

    /** Wikimedia yêu cầu ứng dụng gửi User-Agent riêng, có tên app và cách liên hệ. */
    const val USER_AGENT = "HanPath/1.0 (Android; HUST IT4785 student project)"

    /** Địa chỉ ảnh động thứ tự nét của một chữ Hán, ví dụ 学 -> .../Special:FilePath/%E5%AD%A6-order.gif */
    fun orderGifUrl(hanChar: String): String =
        FILE_PATH + URLEncoder.encode("$hanChar-order.gif", "UTF-8")
}
