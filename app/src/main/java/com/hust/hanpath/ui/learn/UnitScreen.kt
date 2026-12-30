package com.hust.hanpath.ui.learn

import com.hust.hanpath.ui.components.LoadErrorBox
import com.hust.hanpath.ui.components.RowDivider
import com.hust.hanpath.ui.components.RowGroup
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import com.hust.hanpath.ui.components.ExpandableSection
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import androidx.compose.animation.AnimatedVisibility
import com.hust.hanpath.ui.components.starsFor
import com.hust.hanpath.ui.components.ResultHero
import com.hust.hanpath.ui.preview.PreviewData
import com.hust.hanpath.ui.preview.PreviewSurface
import com.hust.hanpath.ui.preview.HanPathPreviews
import com.hust.hanpath.ui.components.hintRes
import com.hust.hanpath.ui.components.labelRes
import com.hust.hanpath.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hust.hanpath.data.content.AnswerKeyDto
import com.hust.hanpath.data.content.CheckDto
import com.hust.hanpath.data.content.GrammarSlideDto
import com.hust.hanpath.data.content.UnitExerciseDto
import com.hust.hanpath.domain.curriculum.Curriculum
import com.hust.hanpath.domain.curriculum.UnitStep
import com.hust.hanpath.ui.AppViewModelProvider
import com.hust.hanpath.ui.components.HanPathTopBar
import com.hust.hanpath.ui.components.LoadingBox
import com.hust.hanpath.ui.components.NeoButton
import com.hust.hanpath.ui.components.NeoButtonKind
import com.hust.hanpath.ui.components.NeoCard
import com.hust.hanpath.ui.components.NeoProgressBar
import com.hust.hanpath.ui.components.OptionButton
import com.hust.hanpath.ui.components.OptionState
import com.hust.hanpath.ui.components.SectionTitle
import com.hust.hanpath.ui.components.SegmentedTabs
import com.hust.hanpath.ui.components.SpeakButton
import com.hust.hanpath.ui.components.Tag
import com.hust.hanpath.ui.theme.HanPathTheme
import com.hust.hanpath.ui.theme.HanziStyle

@Composable
fun UnitRoute(
    onBack: () -> Unit,
    onOpenUnit: (Int) -> Unit,
    viewModel: UnitViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    UnitScreen(
        state = state,
        onBack = onBack,
        events = UnitEvents(
            onSelectStep = viewModel::selectStep,
            onCompleteVocab = viewModel::completeVocab,
            onGoToSlide = viewModel::goToSlide,
            onCompleteGrammar = viewModel::completeGrammar,
            onCompletePractice = viewModel::completePractice,
            onPickAnswer = viewModel::pickAnswer,
            onNextQuestion = viewModel::nextTestQuestion,
            onNewTest = viewModel::newTest,
            onOpenNextUnit = { onOpenUnit(state.unit + 1) },
            onRetry = viewModel::retry
        )
    )
}

/** Sự kiện của màn bài giáo trình (4 bước: từ mới, ngữ pháp, luyện tập, kiểm tra). */
data class UnitEvents(
    val onSelectStep: (UnitStep) -> Unit = {},
    val onCompleteVocab: () -> Unit = {},
    val onGoToSlide: (Int) -> Unit = {},
    val onCompleteGrammar: () -> Unit = {},
    val onCompletePractice: () -> Unit = {},
    val onPickAnswer: (Int) -> Unit = {},
    val onNextQuestion: () -> Unit = {},
    val onNewTest: () -> Unit = {},
    val onOpenNextUnit: () -> Unit = {},
    val onRetry: () -> Unit = {}
)

@Composable
fun UnitScreen(state: UnitUiState, onBack: () -> Unit, events: UnitEvents) {
    Scaffold(
        topBar = { HanPathTopBar(stringResource(R.string.common_bai_x, state.unit, state.info?.chuDe.orEmpty()), onBack) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        if (state.isLoading) {
            LoadingBox(Modifier.padding(innerPadding))
            return@Scaffold
        }
        if (state.loadError) {
            LoadErrorBox(onRetry = events.onRetry, onBack = onBack, modifier = Modifier.padding(innerPadding))
            return@Scaffold
        }
        val done = listOf(
            state.progress.vocabDone, state.progress.grammarDone,
            state.progress.practiceDone, state.isPassed
        )
        LazyColumn(
            modifier = Modifier.padding(innerPadding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item(key = "tabs") {
                SegmentedTabs(
                    options = UnitStep.entries.mapIndexed { i, s -> "${i + 1}. " + stringResource(s.labelRes()) },
                    checked = UnitStep.entries.indices.filter { done[it] }.toSet(),
                    selected = state.step.ordinal,
                    onSelect = { events.onSelectStep(UnitStep.entries[it]) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item(key = "hint") {
                Text(stringResource(state.step.hintRes()), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth())
            }
            when (state.step) {
                UnitStep.VOCAB -> vocabStep(state, events.onCompleteVocab)
                UnitStep.GRAMMAR -> grammarStep(state, events.onGoToSlide, events.onCompleteGrammar)
                UnitStep.PRACTICE -> practiceStep(state, events.onCompletePractice)
                UnitStep.TEST -> testStep(
                    state,
                    onPick = events.onPickAnswer,
                    onNext = events.onNextQuestion,
                    onRetry = events.onNewTest,
                    onOpenNextUnit = events.onOpenNextUnit
                )
            }
        }
    }
}

private val contentWidth = Modifier.widthIn(max = 720.dp).fillMaxWidth()

/** Một dòng trong danh sách: dấu đầu dòng (icon hoặc chấm tròn) thẳng hàng với dòng chữ đầu. */
@Composable
private fun BulletLine(text: String, icon: Int?) {
    Row(verticalAlignment = Alignment.Top) {
        if (icon != null) {
            Icon(painterResource(icon), contentDescription = null, modifier = Modifier.padding(top = 2.dp).size(18.dp), tint = MaterialTheme.colorScheme.onSurface)
        } else {
            Box(Modifier.padding(top = 9.dp, start = 6.dp, end = 6.dp).size(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface))
        }
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}

private fun LazyListScope.vocabStep(state: UnitUiState, onDone: () -> Unit) {
    state.info?.let { info ->
        item(key = "intro") {
            // Giới thiệu luôn hiện; mục tiêu và lưu ý gập lại kèm số mục, bấm mới mở,
            // để phần đầu bài không thành một khối chữ dài trước khi người học thấy từ mới.
            NeoCard(contentWidth, background = HanPathTheme.colors.highlightSoft) {
                Text(info.gioiThieu, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(8.dp))
                ExpandableSection(
                    title = stringResource(R.string.unit_sau_bai_nay_ban_co),
                    meta = stringResource(R.string.unit_x_muc_tieu, info.mucTieu.size),
                    key = "goals-${state.unit}"
                ) {
                    info.mucTieu.forEach { BulletLine(it, R.drawable.ic_check) }
                }
                ExpandableSection(
                    title = stringResource(R.string.unit_luu_y_cho_nguoi_viet),
                    meta = stringResource(R.string.unit_x_luu_y, info.luuY.size),
                    key = "notes-${state.unit}"
                ) {
                    info.luuY.forEach { BulletLine(it, null) }
                }
            }
        }
    }
    val words = state.content?.words.orEmpty()
    item(key = "vocab-title") { SectionTitle(stringResource(R.string.unit_tu_moi, words.size), contentWidth) }
    // Danh sách từ trong một khung có đường kẻ (RowGroup), cùng kiểu với các danh sách khác của app.
    if (words.isNotEmpty()) item(key = "vocab-list") {
        RowGroup(contentWidth) {
            words.forEachIndexed { i, w ->
                if (i > 0) RowDivider()
                Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(w.h, style = HanziStyle.medium, modifier = Modifier.widthIn(min = 72.dp))
                    Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                        Text(w.p, style = MaterialTheme.typography.titleSmall)
                        Text(w.vi, style = MaterialTheme.typography.bodyMedium)
                        if (w.loai.isNotBlank()) {
                            Text(w.loai, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    SpeakButton(w.h)
                }
            }
        }
    }
    item(key = "vocab-done") {
        NeoButton(
            if (state.progress.vocabDone) stringResource(R.string.unit_da_hoc_xong_tu_moi) else stringResource(R.string.unit_da_hoc_xong_tu_moi_2),
            onClick = onDone,
            modifier = contentWidth
        )
    }
}

private fun LazyListScope.grammarStep(state: UnitUiState, onGoTo: (Int) -> Unit, onDone: () -> Unit) {
    val slides = state.slides
    if (slides.isEmpty()) {
        // Bài chưa có slide: hiện cấu trúc ngữ pháp gốc của tài liệu.
        items(state.content?.grammar.orEmpty()) { g ->
            NeoCard(contentWidth) {
                Text("${g.no}. ${g.title}", style = MaterialTheme.typography.titleMedium)
                g.cautruc.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
                g.dich?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                g.cachdung.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
                g.examples.forEach { Text(it, style = HanziStyle.body) }
            }
        }
        item { NeoButton(stringResource(R.string.unit_da_hoc_xong_ngu_phap), onDone, contentWidth) }
        return
    }
    val slide = slides[state.slideIndex.coerceIn(slides.indices)]
    item(key = "slide-progress") {
        Column(contentWidth) {
            Text(stringResource(R.string.unit_diem_ngu_phap_x, state.slideIndex + 1, slides.size), style = MaterialTheme.typography.labelLarge)
            NeoProgressBar((state.slideIndex + 1) / slides.size.toFloat())
        }
    }
    item(key = "slide-${slide.key}") { GrammarSlide(slide) }
    item(key = "slide-nav") {
        Row(contentWidth, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NeoButton(
                stringResource(R.string.common_truoc),
                onClick = { onGoTo(state.slideIndex - 1) },
                kind = NeoButtonKind.SECONDARY,
                enabled = state.slideIndex > 0,
                modifier = Modifier.weight(1f)
            )
            if (state.slideIndex < slides.lastIndex) {
                NeoButton(stringResource(R.string.common_tiep), onClick = { onGoTo(state.slideIndex + 1) }, kind = NeoButtonKind.SECONDARY, modifier = Modifier.weight(1f))
            } else {
                NeoButton(stringResource(R.string.unit_xong_ngu_phap), onClick = onDone, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** Một slide bài giảng: tình huống, công thức, giải thích, quy tắc, so sánh, lỗi hay gặp, ví dụ, tự kiểm tra. */
@Composable
private fun GrammarSlide(slide: GrammarSlideDto) {
    Column(contentWidth, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NeoCard(background = MaterialTheme.colorScheme.primaryContainer) {
            Text(slide.title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
            if (slide.sub.isNotBlank()) Text(slide.sub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        slide.hook?.let { hook ->
            NeoCard {
                Text(stringResource(R.string.unit_tinh_huong), style = MaterialTheme.typography.labelLarge)
                Text(hook.vi, style = MaterialTheme.typography.bodyLarge)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(hook.hz, style = HanziStyle.body)
                        Text(hook.py, style = MaterialTheme.typography.bodySmall)
                    }
                    SpeakButton(hook.hz, isWord = false)
                }
            }
        }
        if (slide.formulas.isNotEmpty()) {
            NeoCard(background = HanPathTheme.colors.highlightSoft) {
                Text(stringResource(R.string.unit_cong_thuc), style = MaterialTheme.typography.labelLarge)
                slide.formulas.forEach { Text(it, style = MaterialTheme.typography.titleMedium) }
            }
        }
        if (slide.explain.isNotEmpty() || slide.rules.isNotEmpty()) {
            NeoCard {
                slide.explain.forEach {
                    Text(it, style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(6.dp))
                }
                if (slide.rules.isNotEmpty()) {
                    Text(stringResource(R.string.unit_quy_tac), style = MaterialTheme.typography.labelLarge)
                    slide.rules.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }
        slide.compare?.let { c ->
            NeoCard {
                Text(stringResource(R.string.unit_so_voi_tieng_viet), style = MaterialTheme.typography.labelLarge)
                Text(c.vi, style = MaterialTheme.typography.bodyLarge)
                Text("${c.zh}  ${c.py}", style = HanziStyle.body)
                Text(c.note, style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (slide.mistakes.isNotEmpty()) {
            NeoCard {
                Text(stringResource(R.string.unit_loi_hay_gap), style = MaterialTheme.typography.labelLarge)
                slide.mistakes.forEach { m ->
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.unit_cau_sai), tint = HanPathTheme.colors.badText, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(m.sai, style = MaterialTheme.typography.bodyLarge, color = HanPathTheme.colors.badText)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(R.drawable.ic_check), contentDescription = stringResource(R.string.unit_cau_dung), tint = HanPathTheme.colors.okText, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(m.dung, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
                    }
                    Text(m.why, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        if (slide.examples.isNotEmpty()) {
            NeoCard {
                Text(stringResource(R.string.unit_vi_du), style = MaterialTheme.typography.labelLarge)
                slide.examples.forEach { e ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(e.hz, style = HanziStyle.body)
                            Text(e.py, style = MaterialTheme.typography.bodySmall)
                            Text(e.vi, style = MaterialTheme.typography.bodyMedium)
                        }
                        SpeakButton(e.hz, isWord = false)
                    }
                    HorizontalDivider()
                }
            }
        }
        slide.check.forEachIndexed { i, c -> SelfCheck(slide.key, i, c) }
        if (slide.recap.isNotEmpty()) {
            NeoCard(background = HanPathTheme.colors.okSoft) {
                Text(stringResource(R.string.unit_ghi_nho), style = MaterialTheme.typography.labelLarge)
                slide.recap.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
}

/** Câu tự kiểm tra trong slide: trạng thái chỉ thuộc về câu này nên giữ cục bộ bằng rememberSaveable. */
@Composable
private fun SelfCheck(slideKey: String, index: Int, check: CheckDto) {
    var picked by rememberSaveable("$slideKey-$index") { mutableStateOf<Int?>(null) }
    NeoCard {
        Text(stringResource(R.string.unit_tu_kiem_tra, index + 1), style = MaterialTheme.typography.labelLarge)
        Text(check.q, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            check.opts.forEachIndexed { i, opt ->
                OptionButton(
                    badge = "ABCDEF".getOrNull(i)?.toString(),
                    text = opt,
                    state = when {
                        picked == null -> OptionState.IDLE
                        i == check.a -> OptionState.CORRECT
                        i == picked -> OptionState.WRONG
                        else -> OptionState.DIMMED
                    },
                    enabled = picked == null,
                    onClick = { picked = i }
                )
            }
        }
        AnimatedVisibility(picked != null) {
            Text(check.why, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

private fun LazyListScope.practiceStep(state: UnitUiState, onDone: () -> Unit) {
    val exercises = state.content?.exercises.orEmpty()
    items(exercises) { ex -> ExerciseCard(ex, state.answers[ex.no]) }
    item(key = "practice-done") {
        NeoButton(stringResource(R.string.unit_da_lam_xong_bai_luyen), onDone, contentWidth)
    }
}

@Composable
private fun ExerciseCard(ex: UnitExerciseDto, key: AnswerKeyDto?) {
    var showAnswer by rememberSaveable("ex-${ex.no}") { mutableStateOf(false) }
    NeoCard(contentWidth) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.common_bai, ex.no), style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            Tag(
                when (ex.kind) {
                    "dialog" -> stringResource(R.string.unit_hoi_thoai)
                    "translate" -> stringResource(R.string.unit_dich)
                    "answer" -> stringResource(R.string.unit_tra_loi)
                    "write" -> stringResource(R.string.unit_viet)
                    else -> stringResource(R.string.unit_khac)
                }
            )
        }
        Text(ex.title, style = MaterialTheme.typography.titleMedium)
        ex.topic?.let { Text(stringResource(R.string.unit_chu_de, it), style = MaterialTheme.typography.bodyMedium) }
        ex.hint?.let { Text(stringResource(R.string.unit_goi_y, it), style = MaterialTheme.typography.bodyMedium) }
        Spacer(Modifier.height(8.dp))
        ex.items.forEachIndexed { i, item ->
            Text("${i + 1}. $item", style = MaterialTheme.typography.bodyLarge)
        }
        if (key != null) {
            TextButton(onClick = { showAnswer = !showAnswer }) {
                Text(if (showAnswer) stringResource(R.string.unit_an_dap_an_mau) else stringResource(R.string.unit_xem_dap_an_mau))
            }
            AnimatedVisibility(showAnswer) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    key.note?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    key.a.forEachIndexed { i, a ->
                        if (!a.isNullOrBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${i + 1}. $a", style = HanziStyle.body, modifier = Modifier.weight(1f))
                                SpeakButton(a, isWord = false)
                            }
                        }
                    }
                    key.tips?.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
    }
}

private fun LazyListScope.testStep(
    state: UnitUiState,
    onPick: (Int) -> Unit,
    onNext: () -> Unit,
    onRetry: () -> Unit,
    onOpenNextUnit: () -> Unit
) {
    val test = state.test
    if (test.finished) {
        val passed = test.score.ratio >= Curriculum.PASS
        item(key = "test-result") {
            Column(contentWidth, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ResultHero(
                    passed = passed,
                    stars = starsFor(test.score.correct, test.score.total),
                    title = if (passed) stringResource(R.string.unit_dat) else stringResource(R.string.unit_chua_dat),
                    subtitle = stringResource(R.string.unit_x_cau_can, test.score.correct, test.score.total, test.score.percent)
                )
                if (passed && state.hasNextUnit) NeoButton(stringResource(R.string.unit_sang_bai, state.unit + 1), onOpenNextUnit, Modifier.fillMaxWidth())
                NeoButton(stringResource(R.string.unit_lam_lai_bai_kiem_tra), onRetry, Modifier.fillMaxWidth(), kind = if (passed) NeoButtonKind.SECONDARY else NeoButtonKind.PRIMARY)
            }
        }
        return
    }
    val q = test.current ?: return
    item(key = "test-progress") {
        Column(contentWidth) {
            Text(stringResource(R.string.common_cau_x, test.index + 1, test.questions.size), style = MaterialTheme.typography.labelLarge)
            NeoProgressBar((test.index + 1) / test.questions.size.toFloat())
        }
    }
    item(key = "test-q-${test.index}") {
        NeoCard(contentWidth) {
            Text(q.prompt, style = if (q.promptIsHanzi) HanziStyle.large else MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                q.options.forEachIndexed { i, opt ->
                    OptionButton(
                        badge = "ABCDEF".getOrNull(i)?.toString(),
                        text = opt,
                        isHanzi = q.optionsAreHanzi,
                        state = when {
                            test.picked == null -> OptionState.IDLE
                            i == q.answer -> OptionState.CORRECT
                            i == test.picked -> OptionState.WRONG
                            else -> OptionState.DIMMED
                        },
                        enabled = test.picked == null,
                        onClick = { onPick(i) }
                    )
                }
            }
            AnimatedVisibility(test.picked != null) {
                Text(q.explain, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
    if (test.picked != null) {
        item(key = "test-next") {
            NeoButton(if (test.index + 1 < test.questions.size) stringResource(R.string.common_cau_tiep) else stringResource(R.string.unit_nop_bai), onNext, contentWidth)
        }
    }
}

@HanPathPreviews
@Composable
internal fun UnitPreview() {
    PreviewSurface {
        UnitScreen(
            state = UnitUiState(
                unit = 1, info = Curriculum.UNIT_INFO[1], isLoading = false, words = PreviewData.words
            ),
            onBack = {}, events = UnitEvents()
        )
    }
}
