package com.hust.hanpath.app

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.hust.hanpath.MainActivity
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Chạy cả app như người dùng thật, trên JVM bằng Robolectric (không cần máy ảo):
 * mở MainActivity, chờ nạp 10.969 từ từ assets vào Room, rồi đi qua 5 tab và vài màn con.
 * Bắt được lỗi lúc chạy mà @Preview không thấy: nạp dữ liệu, ViewModel factory, điều hướng, đọc assets.
 * Ảnh từng bước lưu ở app/build/outputs/run/.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-notnight-xhdpi")
class AppRunTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private var step = 0

    /**
     * Trên máy thật WorkManager tự khởi tạo lúc mở app (androidx.startup, xem manifest đã gộp);
     * Robolectric không chạy ContentProvider đó, nên test khởi tạo bản thử nghiệm.
     */
    @Before
    fun initWorkManager() {
        WorkManagerTestInitHelper.initializeTestWorkManager(ApplicationProvider.getApplicationContext())
    }

    private fun shot(name: String) {
        rule.mainClock.advanceTimeBy(6_000) // cho hiệu ứng hiện thẻ (Entrance) chạy xong
        rule.waitForIdle()
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val dir = File("build/outputs/run").apply { mkdirs() }
        File(dir, "%02d-%s.png".format(++step, name)).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun waitFor(text: String, timeoutMs: Long = 20_000, substring: Boolean = false) {
        rule.waitUntil(timeoutMs) {
            rule.onAllNodes(hasText(text, substring = substring)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** Danh sách lười (LazyColumn) chỉ dựng phần đang thấy: cuộn tới mục cần bấm trước. */
    private fun scrollTo(text: String, substring: Boolean = false) {
        val lists = rule.onAllNodes(hasScrollToNodeAction()).fetchSemanticsNodes()
        if (lists.isNotEmpty()) rule.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasText(text, substring = substring))
    }

    private fun clickText(text: String, substring: Boolean = false): SemanticsNodeInteraction {
        scrollTo(text, substring)
        return rule.onAllNodes(hasText(text, substring = substring) and hasClickAction()).onFirst().apply { performClick() }
    }

    private fun tab(label: String) {
        rule.onAllNodes(hasText(label) and hasClickAction()).onFirst().performClick()
    }

    private fun back() {
        rule.onAllNodes(hasContentDescription("Quay lại") and hasClickAction()).onFirst().performClick()
    }

    @Test
    fun appRunsThroughMainScreens() {
        // 1. Lần mở đầu: nạp dữ liệu rồi vào màn Hôm nay.
        waitFor("Lối tắt", timeoutMs = 180_000)
        shot("hom-nay")

        // 2. Học → mở bài 1 → quay lại → mở từ vựng HSK 1.
        tab("Học")
        waitFor("Lộ trình HSK 1–3")
        waitFor("Làm quen, chào hỏi, gia đình", substring = true) // chờ Room trả danh sách bài
        shot("hoc")
        clickText("Làm quen, chào hỏi, gia đình")
        waitFor("Sau bài này bạn có thể")
        shot("bai-1")
        back()
        waitFor("Lộ trình HSK 1–3")
        scrollTo("Từ vựng theo cấp")
        clickText("HSK 1")
        waitFor("Bài từ vựng", substring = true)
        waitFor("Bạn ở đây")
        shot("hsk-1")
        scrollTo("Bài 7")
        shot("hsk-1-lo-trinh")
        rule.onAllNodes(hasContentDescription("Bài 7,", substring = true)).onFirst().performClick()
        waitFor("Thẻ 1/", substring = true)
        shot("hsk-1-bai-7")
        back()
        back()

        // 3. Luyện thi → làm đề tổng hợp, trả lời câu đầu.
        tab("Luyện")
        waitFor("Đề tổng hợp")
        shot("luyen-thi")
        clickText("Làm đề tổng hợp")
        waitFor("Phần Nghe")
        shot("de-tong-hop")
        back()

        // 4. Tra cứu: gõ pinyin, mở chi tiết từ.
        tab("Tra cứu")
        rule.onAllNodes(hasSetTextAction()).onFirst().performTextInput("xuesheng")
        waitFor("学生", timeoutMs = 20_000)
        shot("tra-cuu")
        rule.onAllNodes(hasText("学生") and hasClickAction()).onFirst().performClick()
        waitFor("Cấu tạo chữ")
        shot("chi-tiet-tu")

        // 5. Tiến độ.
        tab("Tiến độ")
        waitFor("Theo cấp")
        shot("tien-do")
        rule.onAllNodes(hasContentDescription("Mở hồ sơ và cài đặt")).onFirst().performClick()
        waitFor("Thành tích")
        shot("ho-so")
        scrollTo("Giao diện")
        shot("cai-dat")
    }
}
