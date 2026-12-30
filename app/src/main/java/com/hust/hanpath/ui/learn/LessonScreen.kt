package com.hust.hanpath.ui.learn

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import com.hust.hanpath.domain.quiz.QuestionKind
import com.hust.hanpath.ui.components.LeaveGuardDialog
import com.hust.hanpath.ui.components.LoadErrorBox
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Arrangement
import com.hust.hanpath.ui.components.MascotPose
import com.hust.hanpath.ui.components.slideAcross
import com.hust.hanpath.ui.components.starsFor
import com.hust.hanpath.ui.components.resultTitle
import com.hust.hanpath.ui.components.ResultHero
import androidx.compose.animation.AnimatedContent
import com.hust.hanpath.ui.preview.PreviewData
import com.hust.hanpath.ui.preview.PreviewSurface
import com.hust.hanpath.ui.preview.HanPathPreviews
import com.hust.hanpath.ui.components.levelName
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hust.hanpath.R
import com.hust.hanpath.domain.curriculum.Curriculum
import com.hust.hanpath.ui.AppViewModelProvider
import com.hust.hanpath.ui.components.ChoiceQuestionView
import com.hust.hanpath.ui.components.HanPathTopBar
import com.hust.hanpath.ui.components.LoadingBox
import com.hust.hanpath.ui.components.MessageBox
import com.hust.hanpath.ui.components.NeoButton
import com.hust.hanpath.ui.components.NeoButtonKind
import com.hust.hanpath.ui.components.NeoCard
import com.hust.hanpath.ui.components.NeoProgressBar
import com.hust.hanpath.ui.components.WordCard
import com.hust.hanpath.ui.theme.HanPathTheme

@Composable
fun LessonRoute(
    showPinyin: Boolean,
    onBack: () -> Unit,
    onNextLesson: (Int, Int) -> Unit,
    viewModel: LessonViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LessonScreen(
        state = state,
        showPinyin = showPinyin,
        onBack = onBack,
        onGoToCard = viewModel::goToCard,
        onStartQuiz = viewModel::startQuiz,
        onPick = viewModel::pick,
        onNextQuestion = viewModel::nextQuestion,
        onRestart = viewModel::restart,
        onNextLesson = { onNextLesson(state.level, state.index + 1) },
        onRetry = viewModel::retry,
        onSkipListening = { viewModel.skipListening() }
    )
}

/** Màn hình bài từ vựng, không giữ ViewModel: nhận state và các sự kiện (state hoisting, Bài 5) nên @Preview được. */
@Composable
fun LessonScreen(
    state: LessonUiState,
    showPinyin: Boolean,
    onBack: () -> Unit,
    onGoToCard: (Int) -> Unit,
    onStartQuiz: () -> Unit,
    onPick: (Int) -> Unit,
    onNextQuestion: () -> Unit,
    onRestart: () -> Unit,
    onNextLesson: () -> Unit,
    onRetry: () -> Unit = {},
    onSkipListening: () -> Unit = {}
) {
    // Đang làm bài kiểm tra dở: hỏi trước khi rời (nút quay lại trên thanh tiêu đề hoặc cử chỉ vuốt).
    var confirmLeave by rememberSaveable { mutableStateOf(false) }
    val tryBack = { if (state.hasUnsavedWork) confirmLeave = true else onBack() }
    BackHandler(enabled = state.hasUnsavedWork) { confirmLeave = true }
    if (confirmLeave) {
        LeaveGuardDialog(
            title = stringResource(R.string.guard_thoat_kiem_tra),
            body = stringResource(R.string.guard_noi_dung, state.answeredCount, state.questions.size),
            onStay = { confirmLeave = false },
            onLeave = { confirmLeave = false; onBack() }
        )
    }
    Scaffold(
        topBar = {
            HanPathTopBar(stringResource(R.string.lesson_bai, levelName(state.level), state.index + 1), tryBack)
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val content = Modifier.widthIn(max = 640.dp).fillMaxWidth()
            when {
                state.isLoading -> LoadingBox()
                state.loadError -> LoadErrorBox(onRetry = onRetry, onBack = onBack)
                state.isEmpty -> MessageBox(
                    title = stringResource(R.string.lesson_da_het_bai_cua_cap),
                    body = stringResource(R.string.lesson_ban_da_di_het_danh, levelName(state.level)),
                    actionLabel = stringResource(R.string.common_quay_lai),
                    onAction = onBack,
                    pose = MascotPose.CHEER
                )
                state.phase == LessonPhase.STUDY -> StudyPhase(state, showPinyin, onGoToCard, onStartQuiz, content)
                state.phase == LessonPhase.QUIZ -> QuizPhase(state, onPick, onNextQuestion, onSkipListening, content)
                else -> ResultPhase(
                    state = state,
                    onRestart = onRestart,
                    onNext = onNextLesson,
                    onBack = onBack,
                    modifier = content
                )
            }
        }
    }
}

@Composable
private fun StudyPhase(
    state: LessonUiState,
    showPinyin: Boolean,
    onGoTo: (Int) -> Unit,
    onStartQuiz: () -> Unit,
    modifier: Modifier
) {
    val word = state.currentWord ?: return
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.common_the_x, state.cardIndex + 1, state.words.size), style = MaterialTheme.typography.labelLarge)
        NeoProgressBar((state.cardIndex + 1) / state.words.size.toFloat())
        // Đổi thẻ: thẻ mới trượt vào từ phía người học đang đi tới (tiến: từ phải, lùi: từ trái).
        AnimatedContent(
            targetState = state.cardIndex,
            transitionSpec = { slideAcross(forward = targetState > initialState) },
            label = "card"
        ) { index ->
            val w = state.words.getOrNull(index) ?: word
            WordCard(w, state.examples[w.id].orEmpty(), showPinyin = showPinyin)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NeoButton(
                stringResource(R.string.common_truoc),
                onClick = { onGoTo(state.cardIndex - 1) },
                kind = NeoButtonKind.SECONDARY,
                enabled = state.cardIndex > 0,
                modifier = Modifier.weight(1f)
            )
            if (state.cardIndex < state.words.lastIndex) {
                // "Tiếp" là việc chính khi đang lật thẻ: nút tím; "Trước" là nút phụ (audit 1.6).
                NeoButton(stringResource(R.string.common_tiep), onClick = { onGoTo(state.cardIndex + 1) }, modifier = Modifier.weight(1f), icon = R.drawable.ic_arrow_forward)
            } else {
                NeoButton(stringResource(R.string.lesson_lam_bai_kiem_tra), onClick = onStartQuiz, modifier = Modifier.weight(1f))
            }
        }
        if (state.cardIndex < state.words.lastIndex) {
            // Lối tắt cho người đã thuộc: nút chữ, không tranh với nút "Tiếp".
            TextButton(onClick = onStartQuiz, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.lesson_da_thuoc_kiem_tra_luon), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun QuizPhase(state: LessonUiState, onPick: (Int) -> Unit, onNext: () -> Unit, onSkipListening: () -> Unit, modifier: Modifier) {
    val q = state.currentQuestion ?: return
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.common_cau_x, state.questionIndex + 1, state.questions.size), style = MaterialTheme.typography.labelLarge)
        NeoProgressBar((state.questionIndex + 1) / state.questions.size.toFloat())
        AnimatedContent(
            targetState = state.questionIndex,
            transitionSpec = { slideAcross(forward = true) },
            label = "question"
        ) { index ->
            val question = state.questions.getOrNull(index) ?: q
            NeoCard { ChoiceQuestionView(question, if (index == state.questionIndex) state.picked else null, onPick) }
        }
        // Ở chỗ phải giữ im lặng: bỏ câu nghe 15 phút, không tính điểm.
        if (state.picked == null && q.kind == QuestionKind.LISTEN_TO_HANZI) {
            TextButton(onClick = onSkipListening, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.listen_khong_nghe_duoc), style = MaterialTheme.typography.labelLarge)
            }
        }
        if (state.picked != null) {
            NeoButton(
                if (state.questionIndex + 1 < state.questions.size) stringResource(R.string.common_cau_tiep) else stringResource(R.string.common_xem_ket_qua),
                onClick = onNext,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ResultPhase(
    state: LessonUiState,
    onRestart: () -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier
) {
    val score = state.score
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val stars = starsFor(score.correct, score.total)
        ResultHero(
            passed = score.ratio >= Curriculum.PASS,
            stars = stars,
            title = resultTitle(stars),
            subtitle = stringResource(R.string.common_x_cau_dung, score.correct, score.total) +
                if (state.skipped > 0) "\n" + stringResource(R.string.listen_bo_qua_x_cau, state.skipped) else ""
        )
        NeoCard(background = HanPathTheme.colors.okSoft, shadow = 0.dp) {
            Text(
                if (state.addedToReview > 0) stringResource(R.string.lesson_da_them_tu_vao, state.addedToReview)
                else stringResource(R.string.lesson_cac_tu_nay_da_co),
                style = MaterialTheme.typography.bodyLarge
            )
        }
        NeoButton(stringResource(R.string.lesson_hoc_bai_tiep_theo), onClick = onNext, icon = R.drawable.ic_arrow_forward, modifier = Modifier.fillMaxWidth())
        NeoButton(stringResource(R.string.lesson_hoc_lai_bai_nay), onClick = onRestart, kind = NeoButtonKind.SECONDARY, modifier = Modifier.fillMaxWidth())
        NeoButton(stringResource(R.string.lesson_ve_danh_sach_bai), onClick = onBack, kind = NeoButtonKind.SECONDARY, modifier = Modifier.fillMaxWidth())
    }
}

@HanPathPreviews
@Composable
internal fun LessonStudyPreview() {
    PreviewSurface {
        LessonScreen(
            state = LessonUiState(
                level = 1, index = 0, isLoading = false, words = PreviewData.words, cardIndex = 1,
                examples = mapOf(PreviewData.student.id to listOf(PreviewData.example))
            ),
            showPinyin = true, onBack = {}, onGoToCard = {}, onStartQuiz = {}, onPick = {},
            onNextQuestion = {}, onRestart = {}, onNextLesson = {}
        )
    }
}

@HanPathPreviews
@Composable
internal fun LessonQuizPreview() {
    PreviewSurface {
        LessonScreen(
            state = LessonUiState(
                level = 1, index = 0, isLoading = false, words = PreviewData.words, phase = LessonPhase.QUIZ,
                questions = listOf(PreviewData.question), picked = 1, correctCount = 1
            ),
            showPinyin = true, onBack = {}, onGoToCard = {}, onStartQuiz = {}, onPick = {},
            onNextQuestion = {}, onRestart = {}, onNextLesson = {}
        )
    }
}
