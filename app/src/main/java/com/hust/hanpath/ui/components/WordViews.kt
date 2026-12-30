package com.hust.hanpath.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.graphics.PathEffect
import com.hust.hanpath.ui.theme.HanPathMotion
import com.hust.hanpath.ui.theme.HanPathTheme
import com.hust.hanpath.ui.theme.HanPathShapes
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import com.hust.hanpath.ui.preview.PreviewData
import com.hust.hanpath.ui.preview.PreviewSurface
import com.hust.hanpath.ui.preview.HanPathPreviews
import com.hust.hanpath.ui.components.levelName
import com.hust.hanpath.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hust.hanpath.domain.model.ExampleSentence
import com.hust.hanpath.domain.model.Word
import com.hust.hanpath.domain.quiz.ChoiceQuestion
import com.hust.hanpath.domain.quiz.QuestionKind
import com.hust.hanpath.ui.theme.HanziStyle

/** Thẻ từ: chữ Hán lớn, pinyin, nghĩa, nút đọc thường/chậm, mở xem thứ tự nét (AnimatedVisibility). */
@Composable
fun WordCard(
    word: Word,
    examples: List<ExampleSentence>,
    modifier: Modifier = Modifier,
    showPinyin: Boolean = true
) {
    var showStrokes by rememberSaveable(word.id) { mutableStateOf(false) }
    NeoCard(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Tag(levelName(word.level))
            Spacer(Modifier.weight(1f))
            SpeakButton(word.hanzi)
            SpeakButton(word.hanzi, slow = true)
        }
        HanziTile(word.hanzi, stringResource(R.string.word_doc_la, word.hanzi, word.pinyin), imageWordId = word.id)
        if (showPinyin) {
            Text(
                word.pinyin,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(word.meaning, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        if (word.meaningVi.isNotBlank() && word.meaningEn.isNotBlank()) {
            Text(
                word.meaningEn,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (examples.isNotEmpty()) {
            HorizontalDivider(Modifier.fillMaxWidth().padding(vertical = 12.dp))
            examples.forEach { ExampleRow(it) }
        }
        TextButton(onClick = { showStrokes = !showStrokes }) {
            Text(if (showStrokes) stringResource(R.string.word_an_thu_tu_net) else stringResource(R.string.word_xem_thu_tu_net))
        }
        AnimatedVisibility(visible = showStrokes) {
            StrokeOrderPanel(word.hanzi)
        }
    }
}

/** Một câu ví dụ: chữ Hán, pinyin, chú giải từng từ; bấm loa để nghe cả câu. */
@Composable
fun ExampleRow(example: ExampleSentence, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f)) {
            Text(example.hanzi, style = HanziStyle.body)
            if (example.pinyin.isNotBlank()) {
                Text(example.pinyin, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (example.glosses.isNotEmpty()) {
                Text(
                    example.glosses.joinToString(" · ") { "${it.word}: ${it.meaning}" },
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        SpeakButton(example.hanzi, isWord = false)
    }
}

/** Câu hỏi trắc nghiệm 4 lựa chọn dùng chung cho bài học và bài kiểm tra. */
@Composable
fun ChoiceQuestionView(
    question: ChoiceQuestion,
    picked: Int?,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        when (question.kind) {
            QuestionKind.HANZI_TO_MEANING -> {
                Text(stringResource(R.string.common_chu_nay_nghia_la_gi), style = MaterialTheme.typography.labelLarge)
                Text(question.prompt, style = HanziStyle.large)
            }
            QuestionKind.MEANING_TO_HANZI -> {
                Text(stringResource(R.string.word_chon_chu_han_dung_nghia), style = MaterialTheme.typography.labelLarge)
                Text(question.prompt, style = MaterialTheme.typography.headlineSmall)
            }
            QuestionKind.PICTURE_TO_HANZI -> {
                Text(stringResource(R.string.word_hinh_nay_la_tu_nao), style = MaterialTheme.typography.labelLarge)
                if (rememberVocabImage(question.word.id) != null) {
                    VocabImage(question.word.id, VocabImageSize.QUESTION, Modifier.align(Alignment.CenterHorizontally))
                } else {
                    Text(question.prompt, style = MaterialTheme.typography.headlineSmall)
                }
            }
            QuestionKind.LISTEN_TO_HANZI -> {
                Text(stringResource(R.string.common_nghe_va_chon_chu_dung), style = MaterialTheme.typography.labelLarge)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SpeakButton(question.word.hanzi)
                    SpeakButton(question.word.hanzi, slow = true)
                    Text(stringResource(R.string.word_bam_loa_de_nghe), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        question.options.forEachIndexed { i, option ->
            OptionButton(
                badge = "ABCDEF".getOrNull(i)?.toString(),
                text = option,
                isHanzi = question.kind != QuestionKind.HANZI_TO_MEANING,
                state = when {
                    picked == null -> OptionState.IDLE
                    i == question.answer -> OptionState.CORRECT
                    i == picked -> OptionState.WRONG
                    else -> OptionState.DIMMED
                },
                enabled = picked == null,
                onClick = { onPick(i) }
            )
        }
        AnimatedVisibility(
            visible = picked != null,
            enter = fadeIn(HanPathMotion.state()) + expandVertically(HanPathMotion.state())
        ) {
            val ok = picked == question.answer
            FeedbackBanner(ok = ok, message = stringResource(if (ok) R.string.word_feedback_correct else R.string.word_feedback_wrong, question.explain))
        }
    }
}

@HanPathPreviews
@Composable
internal fun WordCardPreview() {
    PreviewSurface {
        WordCard(PreviewData.student, examples = listOf(PreviewData.example), modifier = Modifier.padding(16.dp))
    }
}

@HanPathPreviews
@Composable
internal fun ChoiceQuestionPreview() {
    PreviewSurface {
        ChoiceQuestionView(PreviewData.question, picked = 2, onPick = {}, modifier = Modifier.padding(16.dp))
    }
}

@HanPathPreviews
@Composable
internal fun PictureQuestionPreview() {
    PreviewSurface {
        ChoiceQuestionView(
            question = PreviewData.question.copy(
                kind = QuestionKind.PICTURE_TO_HANZI,
                prompt = "học sinh",
                options = listOf("老师", "学生", "你好", "喜欢")
            ),
            picked = null,
            onPick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

/** Dải phản hồi sau khi trả lời: nền xanh/đỏ nhạt, hình dán dấu tích / bóng đèn gợi ý, lời nhắn và giải thích. */
@Composable
fun FeedbackBanner(ok: Boolean, message: String, modifier: Modifier = Modifier, detail: String? = null) {
    val colors = HanPathTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .neoBox(if (ok) colors.okSoft else colors.badSoft, colors.line, shadow = 0.dp, shape = HanPathShapes.control)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Sticker(if (ok) R.drawable.st_correct else R.drawable.st_hint, size = StickerSize.ROW)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(message, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            if (!detail.isNullOrBlank()) {
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/**
 * Chữ Hán đặt trên "ô giấy tập viết" vàng nhạt có đường kẻ chữ thập nét đứt, như vở luyện chữ.
 * Dùng cho thẻ từ trong bài học và đầu màn chi tiết từ.
 */
@Composable
fun HanziTile(hanzi: String, description: String, modifier: Modifier = Modifier, imageWordId: String? = null) {
    val image = imageWordId?.let { rememberVocabImage(it) }
    val grid = HanPathTheme.colors.line.copy(alpha = 0.18f)
    Box(
        modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clip(HanPathShapes.card)
            .background(HanPathTheme.colors.highlightSoft)
            .drawBehind {
                val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                drawLine(grid, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), 2f, pathEffect = dash)
                drawLine(grid, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 2f, pathEffect = dash)
            }
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        // Có ảnh minh hoạ (bản 1.7): ảnh bên trái, chữ bên phải, cùng nằm trong ô kẻ ô ly.
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (image != null && imageWordId != null) {
                VocabImage(imageWordId, VocabImageSize.CARD, framed = false)
                Spacer(Modifier.width(12.dp))
            }
            Text(
                hanzi,
                style = HanziStyle.display,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { contentDescription = description }
            )
        }
    }
}
