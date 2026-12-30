package com.hust.hanpath.ui.preview

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.hust.hanpath.domain.model.CharInfo
import com.hust.hanpath.domain.model.ExampleSentence
import com.hust.hanpath.domain.model.Gloss
import com.hust.hanpath.domain.model.Word
import com.hust.hanpath.domain.quiz.ChoiceQuestion
import com.hust.hanpath.domain.quiz.QuestionKind
import com.hust.hanpath.ui.theme.HanPathTheme

/**
 * Xem trước mỗi màn hình ở 2 chế độ sáng và tối (multipreview annotation).
 * Gắn @HanPathPreviews lên một hàm @Composable là Android Studio vẽ cả hai bản.
 */
@Preview(name = "Sáng", showBackground = true, widthDp = 380, heightDp = 760)
@Preview(
    name = "Tối", showBackground = true, widthDp = 380, heightDp = 760,
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL
)
annotation class HanPathPreviews

/** Xem trước trên màn hình rộng (máy tính bảng nằm ngang). */
@Preview(name = "Máy tính bảng", showBackground = true, widthDp = 1000, heightDp = 640)
annotation class TabletPreview

/** Bọc nội dung xem trước trong theme của app và nền đúng màu. */
@Composable
fun PreviewSurface(content: @Composable () -> Unit) {
    HanPathTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(Modifier.fillMaxSize()) { content() }
        }
    }
}

/** Dữ liệu giả, chỉ dùng cho @Preview (không đụng tới Room hay mạng). */
object PreviewData {
    val student = Word(
        id = "1-0207", level = 1, order = 12, hanzi = "学生", traditional = "學生", pinyin = "xuésheng",
        meaningVi = "học sinh; sinh viên", meaningEn = "student", partsOfSpeech = listOf("n"),
        chars = listOf(
            CharInfo("学", "子", "⿱⺍冖子", "đứa trẻ (子) dưới mái nhà học bài"),
            CharInfo("生", "生", "⿱𠂉土", "cây non mọc lên từ đất")
        )
    )
    val hello = Word(
        id = "hsk1-你好", level = 1, order = 1, hanzi = "你好", traditional = "你好", pinyin = "nǐ hǎo",
        meaningVi = "xin chào", meaningEn = "hello", partsOfSpeech = listOf("phrase"), chars = emptyList()
    )
    val like = Word(
        id = "hsk1-喜欢", level = 1, order = 30, hanzi = "喜欢", traditional = "喜歡", pinyin = "xǐhuan",
        meaningVi = "thích", meaningEn = "to like", partsOfSpeech = listOf("v"), chars = emptyList()
    )
    val teacher = Word(
        id = "1-0228", level = 1, order = 13, hanzi = "老师", traditional = "老師", pinyin = "lǎoshī",
        meaningVi = "giáo viên", meaningEn = "teacher", partsOfSpeech = listOf("n"), chars = emptyList()
    )
    val words = listOf(hello, student, teacher, like)

    val example = ExampleSentence(
        hanzi = "我是学生。", pinyin = "Wǒ shì xuésheng.",
        glosses = listOf(Gloss("我", "tôi"), Gloss("是", "là"), Gloss("学生", "học sinh"))
    )

    val question = ChoiceQuestion(
        word = student.toQuizWord(),
        kind = QuestionKind.HANZI_TO_MEANING,
        prompt = student.hanzi,
        options = listOf("giáo viên", "học sinh", "xin chào", "thích"),
        answer = 1,
        explain = "学生 (xuésheng): học sinh"
    )
}
