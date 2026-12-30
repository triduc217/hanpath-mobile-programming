package com.hust.hanpath.ui

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.hust.hanpath.ui.components.ChoiceQuestionPreview
import com.hust.hanpath.ui.components.PictureQuestionPreview
import com.hust.hanpath.ui.components.PageErrorPreview
import com.hust.hanpath.ui.components.SkeletonPreview
import com.hust.hanpath.ui.progress.ProgressEmptyPreview
import com.hust.hanpath.ui.today.TodayNewUserPreview
import com.hust.hanpath.ui.practice.ExamListeningPreview
import com.hust.hanpath.ui.components.ComponentsPreview
import com.hust.hanpath.ui.components.MascotPreview
import com.hust.hanpath.ui.components.WordCardPreview
import com.hust.hanpath.ui.learn.LearnPreview
import com.hust.hanpath.ui.learn.LearnTabletPreview
import com.hust.hanpath.ui.learn.LessonQuizPreview
import com.hust.hanpath.ui.learn.LessonStudyPreview
import com.hust.hanpath.ui.learn.LevelPreview
import com.hust.hanpath.ui.profile.AvatarPickerPreview
import com.hust.hanpath.ui.profile.ProfilePreview
import com.hust.hanpath.ui.learn.LevelAdvancedPreview
import com.hust.hanpath.ui.learn.UnitPreview
import com.hust.hanpath.ui.lookup.LookupPreview
import com.hust.hanpath.ui.lookup.WordDetailPreview
import com.hust.hanpath.ui.practice.ExamPreview
import com.hust.hanpath.ui.practice.PracticePreview
import com.hust.hanpath.ui.practice.ExamDialogPreview
import com.hust.hanpath.ui.practice.ExamPartPreview
import com.hust.hanpath.ui.practice.ExamMixedResultPreview
import com.hust.hanpath.ui.practice.ExamExplainPreview
import com.hust.hanpath.ui.practice.ExplainOpenPreview
import com.hust.hanpath.ui.practice.ReadingPreview
import com.hust.hanpath.ui.progress.BookmarksEmptyPreview
import com.hust.hanpath.ui.progress.BookmarksPreview
import com.hust.hanpath.ui.progress.ProgressPreview
import com.hust.hanpath.ui.review.ReviewPreview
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
 * Vẽ thử mọi @Preview của app trên máy tính (Robolectric) để chắc chắn không hàm Preview nào bị lỗi,
 * đồng thời lưu ảnh vào app/build/outputs/previews để xem lại hoặc đưa vào báo cáo.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PreviewRenderTest(private val name: String, private val dark: Boolean, private val preview: @Composable () -> Unit) {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersWithoutCrashing() {
        val size = when (name) {
            "LearnTablet" -> "w1000dp-h640dp"
            "Progress" -> "w380dp-h2400dp" // cao hơn để thấy cả phần Cài đặt ở cuối màn hình
            "Today", "Learn", "ExamDialog", "ExamMixedResult", "ExamExplain" -> "w380dp-h1400dp"
            "Practice" -> "w380dp-h1700dp"
            "Level" -> "w380dp-h1500dp"
            "Profile" -> "w380dp-h3000dp"
            else -> "w380dp-h760dp"
        }
        RuntimeEnvironment.setQualifiers("$size" + (if (dark) "-night" else "-notnight") + "-xhdpi")
        composeRule.setContent { preview() }
        // Cho các hiệu ứng xuất hiện (sao bật ra, số đếm, cột biểu đồ) chạy xong rồi mới chụp.
        composeRule.mainClock.advanceTimeBy(3_000)
        composeRule.waitForIdle()

        val bitmap = composeRule.onRoot().captureToImage().asAndroidBitmap()
        assertTrue(bitmap.width > 0 && bitmap.height > 0)
        val dir = File("build/outputs/previews").apply { mkdirs() }
        File(dir, "$name${if (dark) "-dark" else ""}.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    companion object {
        private val previews: List<Pair<String, @Composable () -> Unit>> = listOf(
            "Today" to { TodayPreview() },
            "Learn" to { LearnPreview() },
            "LearnTablet" to { LearnTabletPreview() },
            "LessonStudy" to { LessonStudyPreview() },
            "LessonQuiz" to { LessonQuizPreview() },
            "Level" to { LevelPreview() },
            "Profile" to { ProfilePreview() },
            "PictureQuestion" to { PictureQuestionPreview() },
            "PageError" to { PageErrorPreview() },
            "Skeleton" to { SkeletonPreview() },
            "ProgressEmpty" to { ProgressEmptyPreview() },
            "TodayNewUser" to { TodayNewUserPreview() },
            "ExamListening" to { ExamListeningPreview() },
            "AvatarPicker" to { AvatarPickerPreview() },
            "LevelAdvanced" to { LevelAdvancedPreview() },
            "Unit" to { UnitPreview() },
            "Lookup" to { LookupPreview() },
            "WordDetail" to { WordDetailPreview() },
            "Practice" to { PracticePreview() },
            "Exam" to { ExamPreview() },
            "ExamDialog" to { ExamDialogPreview() },
            "ExamPart" to { ExamPartPreview() },
            "ExamMixedResult" to { ExamMixedResultPreview() },
            "ExamExplain" to { ExamExplainPreview() },
            "ExplainOpen" to { ExplainOpenPreview() },
            "Reading" to { ReadingPreview() },
            "Bookmarks" to { BookmarksPreview() },
            "BookmarksEmpty" to { BookmarksEmptyPreview() },
            "Progress" to { ProgressPreview() },
            "Review" to { ReviewPreview() },
            "WordCard" to { WordCardPreview() },
            "ChoiceQuestion" to { ChoiceQuestionPreview() },
            "Components" to { ComponentsPreview() },
            "Mascot" to { MascotPreview() }
        )

        /** Mọi Preview ở chế độ sáng, thêm chế độ tối cho 5 màn hình chính. */
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0} dark={1}")
        fun data(): List<Array<Any>> {
            val darkToo = setOf("Today", "Learn", "Practice", "Lookup", "Progress", "Mascot", "LessonQuiz", "WordDetail", "ExamDialog", "Components", "ExamExplain", "Unit", "Level", "Profile", "Bookmarks", "PageError")
            return previews.map { (n, p) -> arrayOf<Any>(n, false, p) } +
                previews.filter { it.first in darkToo }.map { (n, p) -> arrayOf<Any>(n, true, p) }
        }
    }
}
