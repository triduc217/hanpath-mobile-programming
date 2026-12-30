package com.hust.hanpath

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hust.hanpath.domain.quiz.ChoiceQuestion
import com.hust.hanpath.domain.quiz.QuestionKind
import com.hust.hanpath.domain.quiz.QuizWord
import com.hust.hanpath.ui.components.ChoiceQuestionView
import com.hust.hanpath.ui.theme.HanPathTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Kiểm thử giao diện Compose theo mẫu của Bài 5.
 * Nằm trong src/sharedTest nên chạy được cả hai cách: trên máy tính bằng Robolectric (./gradlew testDebugUnitTest)
 * và trên điện thoại/máy ảo thật (./gradlew connectedDebugAndroidTest).
 */
@RunWith(AndroidJUnit4::class)
class ChoiceQuestionUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val question = ChoiceQuestion(
        word = QuizWord("1", "好", "hǎo", "tốt"),
        kind = QuestionKind.HANZI_TO_MEANING,
        prompt = "好",
        options = listOf("bạn", "tốt", "tôi", "người"),
        answer = 1,
        explain = "好 (hǎo): tốt"
    )

    private fun setContent() {
        composeTestRule.setContent {
            HanPathTheme(darkTheme = false) {
                // State hoisting: câu trả lời đang chọn nằm ở đây, view chỉ nhận giá trị và callback.
                var picked by remember { mutableStateOf<Int?>(null) }
                ChoiceQuestionView(question, picked, onPick = { picked = it })
            }
        }
    }

    @Test
    fun wrongAnswer_showsFeedbackAndCorrectOption() {
        setContent()
        composeTestRule.onNodeWithText("Chữ này nghĩa là gì?").assertIsDisplayed()

        composeTestRule.onNodeWithText("tôi").performClick()

        composeTestRule.onNodeWithText("Chưa đúng. 好 (hǎo): tốt").assertIsDisplayed()
        composeTestRule.onNodeWithText("tốt").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Đáp án đúng")
        )
        // Đã chọn rồi thì không chọn lại được.
        composeTestRule.onNodeWithText("bạn").assertIsNotEnabled()
    }

    @Test
    fun rightAnswer_showsPraise() {
        setContent()
        composeTestRule.onNodeWithText("tốt").performClick()
        composeTestRule.onNodeWithText("Đúng rồi! 好 (hǎo): tốt").assertIsDisplayed()
    }
}
