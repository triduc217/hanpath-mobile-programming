package com.hust.hanpath.ui.review

import com.hust.hanpath.ui.components.LoadErrorBox
import com.hust.hanpath.ui.components.VocabImage
import com.hust.hanpath.ui.components.VocabImageSize
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.heightIn
import android.app.Activity
import com.hust.hanpath.ui.components.Sticker
import com.hust.hanpath.ui.components.StickerSize
import com.hust.hanpath.ui.components.skillSticker
import com.hust.hanpath.ui.components.MascotPose
import com.hust.hanpath.ui.components.starsFor
import com.hust.hanpath.ui.components.ResultHero
import androidx.compose.ui.platform.LocalResources
import com.hust.hanpath.domain.srs.SrsCard
import com.hust.hanpath.ui.preview.PreviewData
import com.hust.hanpath.ui.preview.PreviewSurface
import com.hust.hanpath.ui.preview.HanPathPreviews
import com.hust.hanpath.ui.components.labelRes
import androidx.compose.ui.res.stringResource
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hust.hanpath.R
import com.hust.hanpath.domain.srs.Grade
import com.hust.hanpath.domain.srs.Skill
import com.hust.hanpath.ui.AppViewModelProvider
import com.hust.hanpath.ui.components.DrawingPad
import com.hust.hanpath.ui.components.HanPathTopBar
import com.hust.hanpath.ui.components.LoadingBox
import com.hust.hanpath.ui.components.LocalSpeechPlayer
import com.hust.hanpath.ui.components.MessageBox
import com.hust.hanpath.ui.components.NeoButton
import com.hust.hanpath.ui.components.NeoButtonKind
import com.hust.hanpath.ui.components.NeoCard
import com.hust.hanpath.ui.components.NeoProgressBar
import com.hust.hanpath.ui.components.OptionButton
import com.hust.hanpath.ui.components.OptionState
import com.hust.hanpath.ui.components.SpeakButton
import com.hust.hanpath.ui.components.StrokeOrderPanel
import com.hust.hanpath.ui.theme.HanPathTheme
import com.hust.hanpath.ui.theme.HanziStyle
import kotlinx.coroutines.launch

@Composable
fun ReviewRoute(
    onBack: () -> Unit,
    onOpenLearn: () -> Unit,
    viewModel: ReviewViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    // LocalResources (không dùng context.getString) để chữ cập nhật đúng khi đổi cấu hình máy.
    val resources = LocalResources.current

    // Nhận dạng giọng nói bằng Intent ngầm định (implicit intent, Bài 7): Android tự chọn app xử lý.
    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val heard = if (result.resultCode == Activity.RESULT_OK) {
            result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        } else null
        viewModel.onHeard(heard)
    }
    val startListening: () -> Unit = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "zh-CN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, resources.getString(R.string.review_doc_to_tu_nay))
        }
        try {
            speechLauncher.launch(intent)
        } catch (e: ActivityNotFoundException) {
            viewModel.reveal()
            scope.launch { snackbar.showSnackbar(resources.getString(R.string.review_may_chua_co_ung_dung)) }
        }
    }

    ReviewScreen(
        state = state,
        snackbar = snackbar,
        onBack = onBack,
        onOpenLearn = onOpenLearn,
        onListen = startListening,
        onPick = viewModel::pick,
        onReveal = viewModel::reveal,
        onGrade = viewModel::grade,
        onReload = viewModel::load,
        onSkipListening = { viewModel.skipListening() }
    )
}

@Composable
fun ReviewScreen(
    state: ReviewUiState,
    onBack: () -> Unit,
    onOpenLearn: () -> Unit,
    onListen: () -> Unit,
    onPick: (Int) -> Unit,
    onReveal: () -> Unit,
    onGrade: (Grade) -> Unit,
    onReload: () -> Unit,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
    onSkipListening: () -> Unit = {}
) {
    Scaffold(
        topBar = { HanPathTopBar(stringResource(R.string.common_on_tap), onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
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
            val width = Modifier.widthIn(max = 600.dp).fillMaxWidth()
            when {
                state.isLoading -> LoadingBox(message = stringResource(R.string.review_dang_chuan_bi_the_on))
                state.loadError -> LoadErrorBox(onRetry = onReload, onBack = onBack)
                state.isEmpty -> MessageBox(
                    title = stringResource(R.string.review_chua_co_the_nao_den),
                    body = stringResource(R.string.review_hoc_them_bai_tu_vung),
                    actionLabel = stringResource(R.string.review_di_hoc_bai_moi),
                    onAction = onOpenLearn,
                    pose = MascotPose.SLEEP
                )
                state.finished -> SessionSummary(state, onBack, onReload, width)
                else -> ReviewCard(state, onPick, onReveal, onGrade, onListen, onSkipListening, width)
            }
        }
    }
}

@Composable
private fun ReviewCard(
    state: ReviewUiState,
    onPick: (Int) -> Unit,
    onReveal: () -> Unit,
    onGrade: (Grade) -> Unit,
    onListen: () -> Unit,
    onSkipListening: () -> Unit,
    modifier: Modifier
) {
    val item = state.current ?: return
    val word = item.word
    val player = LocalSpeechPlayer.current

    // Kỹ năng Nghe: tự đọc từ khi thẻ hiện ra (LaunchedEffect chạy lại khi khoá đổi).
    LaunchedEffect(item.card.id, state.position) {
        if (item.card.skill == Skill.LISTEN) player?.speakWord(word.hanzi)
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.common_the_x, state.position + 1, state.queue.size), style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            Sticker(skillSticker(item.card.skill), size = StickerSize.SECTION)
            Spacer(Modifier.width(4.dp))
            Text(stringResource(item.card.skill.labelRes()), style = MaterialTheme.typography.titleSmall)
        }
        NeoProgressBar(state.position / state.queue.size.toFloat().coerceAtLeast(1f))

        NeoCard {
            when (item.card.skill) {
                Skill.READ -> {
                    Text(stringResource(R.string.common_chu_nay_nghia_la_gi), style = MaterialTheme.typography.labelLarge)
                    Text(word.hanzi, style = HanziStyle.display, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
                Skill.LISTEN -> {
                    Text(stringResource(R.string.common_nghe_va_chon_chu_dung), style = MaterialTheme.typography.labelLarge)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        SpeakButton(word.hanzi)
                        SpeakButton(word.hanzi, slow = true)
                    }
                }
                Skill.WRITE -> {
                    Text(stringResource(R.string.review_viet_chu_han_cua_tu), style = MaterialTheme.typography.labelLarge)
                    Text(word.shortMeaning, style = MaterialTheme.typography.headlineSmall)
                    Text(word.pinyin, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    DrawingPad(resetKey = item.card.id + state.position)
                }
                Skill.SPEAK -> {
                    Text(stringResource(R.string.review_doc_to_tu_nay), style = MaterialTheme.typography.labelLarge)
                    Text(word.hanzi, style = HanziStyle.display, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    Text(word.shortMeaning, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    if (!state.revealed) {
                        NeoButton(stringResource(R.string.review_bam_roi_noi), onListen, Modifier.fillMaxWidth(), icon = R.drawable.ic_mic)
                    }
                }
            }

            if (item.isMultipleChoice) {
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item.options.forEachIndexed { i, opt ->
                        OptionButton(
                            badge = "ABCDEF".getOrNull(i)?.toString(),
                            text = opt,
                            isHanzi = item.card.skill == Skill.LISTEN,
                            state = when {
                                state.picked == null -> OptionState.IDLE
                                i == item.answer -> OptionState.CORRECT
                                i == state.picked -> OptionState.WRONG
                                else -> OptionState.DIMMED
                            },
                            enabled = state.picked == null,
                            onClick = { onPick(i) }
                        )
                    }
                }
            }

            AnimatedVisibility(visible = state.revealed) {
                Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.heard?.let { heard ->
                        val ok = state.heardMatches == true
                        Text(
                            if (heard.isBlank()) stringResource(R.string.review_heard_nothing)
                            else if (ok) stringResource(R.string.review_heard_ok, heard)
                            else stringResource(R.string.review_heard, heard),
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (ok) HanPathTheme.colors.okText else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(word.hanzi, style = HanziStyle.large)
                            Text(word.pinyin, style = MaterialTheme.typography.titleMedium)
                            Text(word.meaning, style = MaterialTheme.typography.bodyMedium)
                        }
                        // Ảnh minh hoạ chỉ hiện sau khi trả lời, để không lộ đáp án (review 1.7).
                        VocabImage(word.id, VocabImageSize.ROW, Modifier.padding(end = 4.dp))
                        SpeakButton(word.hanzi)
                    }
                    if (item.card.skill == Skill.WRITE) StrokeOrderPanel(word.hanzi)
                }
            }
        }

        if (!state.revealed && state.picked == null && item.card.skill == Skill.LISTEN) {
            TextButton(onClick = onSkipListening, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.listen_khong_nghe_duoc), style = MaterialTheme.typography.labelLarge)
            }
        }
        // Nút chấm điểm. Trắc nghiệm sai thì chỉ có "Tiếp" (tính là Sai).
        if (state.revealed) {
            if (item.isMultipleChoice && state.answeredCorrectly == false) {
                NeoButton(stringResource(R.string.common_tiep), onClick = { onGrade(Grade.AGAIN) }, modifier = Modifier.fillMaxWidth())
            } else {
                Text(stringResource(R.string.review_ban_nho_tu_nay_the), style = MaterialTheme.typography.labelLarge)
                GradeButtons(showAgain = !item.isMultipleChoice, onGrade = onGrade)
            }
        } else if (!item.isMultipleChoice && item.card.skill == Skill.WRITE) {
            NeoButton(stringResource(R.string.review_xem_dap_an), onClick = onReveal, modifier = Modifier.fillMaxWidth())
        } else if (item.card.skill == Skill.SPEAK) {
            NeoButton(stringResource(R.string.review_bo_qua_noi_tu_cham), onClick = onReveal, kind = NeoButtonKind.SECONDARY, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun GradeButtons(showAgain: Boolean, onGrade: (Grade) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val grades = if (showAgain) Grade.entries else Grade.entries.drop(1)
        grades.forEach { g ->
            // Chỉ "Được" là nút cam (lựa chọn thường gặp nhất); các mức còn lại là nút phụ.
            NeoButton(
                stringResource(g.labelRes()),
                onClick = { onGrade(g) },
                modifier = Modifier.weight(1f),
                kind = if (g == Grade.GOOD) NeoButtonKind.PRIMARY else NeoButtonKind.SECONDARY
            )
        }
    }
}

@Composable
private fun SessionSummary(state: ReviewUiState, onBack: () -> Unit, onMore: () -> Unit, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val stars = starsFor(state.correct, state.reviewed)
        ResultHero(
            passed = state.reviewed == 0 || state.correct * 5 >= state.reviewed * 4,
            stars = stars,
            title = stringResource(R.string.review_xong_phien_on),
            subtitle = stringResource(R.string.review_da_on_the_nho, state.reviewed, state.correct)
        )
        NeoButton(stringResource(R.string.review_on_tiep_neu_con_the), onMore, Modifier.fillMaxWidth())
        NeoButton(stringResource(R.string.review_ve_man_hinh_truoc), onBack, Modifier.fillMaxWidth(), kind = NeoButtonKind.SECONDARY)
    }
}

@HanPathPreviews
@Composable
internal fun ReviewPreview() {
    PreviewSurface {
        ReviewScreen(
            state = ReviewUiState(
                isLoading = false,
                queue = listOf(
                    ReviewItem(
                        card = SrsCard(PreviewData.student.id, Skill.READ, due = 0, updated = 0),
                        word = PreviewData.student,
                        options = listOf("giáo viên", "học sinh", "xin chào", "thích"),
                        answer = 1
                    )
                )
            ),
            onBack = {}, onOpenLearn = {}, onListen = {}, onPick = {}, onReveal = {}, onGrade = {}, onReload = {}
        )
    }
}
