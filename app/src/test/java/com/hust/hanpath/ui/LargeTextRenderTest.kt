package com.hust.hanpath.ui

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.hust.hanpath.ui.learn.UnitPreview
import com.hust.hanpath.ui.practice.ExamDialogPreview
import com.hust.hanpath.ui.practice.PracticePreview
import com.hust.hanpath.ui.progress.ProgressPreview
import com.hust.hanpath.ui.today.TodayPreview
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Vẽ các màn chính khi người dùng đặt cỡ chữ lớn (130%, như Cài đặt → Hiển thị → Cỡ chữ),
 * để thấy chữ có bị cắt, tràn hay dồn thành khối không (Bài 4: đơn vị sp theo cỡ chữ của máy).
 * Ảnh lưu thành <tên>-big.png cạnh các ảnh Preview.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LargeTextRenderTest(private val name: String, private val preview: @Composable () -> Unit) {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersWithLargeText() {
        RuntimeEnvironment.setQualifiers(if (name == "Progress") "w380dp-h2600dp-notnight-xhdpi" else "w380dp-h1600dp-notnight-xhdpi")
        composeRule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale = 1.3f)) { preview() }
        }
        composeRule.mainClock.advanceTimeBy(3_000)
        composeRule.waitForIdle()
        val bitmap = composeRule.onRoot().captureToImage().asAndroidBitmap()
        assertTrue(bitmap.width > 0 && bitmap.height > 0)
        val dir = File("build/outputs/previews").apply { mkdirs() }
        File(dir, "$name-big.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun data(): List<Array<Any>> = listOf<Pair<String, @Composable () -> Unit>>(
            "Today" to { TodayPreview() },
            "Practice" to { PracticePreview() },
            "ExamDialog" to { ExamDialogPreview() },
            "ExamExplain" to { com.hust.hanpath.ui.practice.ExamExplainPreview() },
            "Unit" to { UnitPreview() },
            "Progress" to { ProgressPreview() }
        ).map { (n, p) -> arrayOf(n, p) }
    }
}
