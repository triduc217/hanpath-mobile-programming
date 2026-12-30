package com.hust.hanpath.ui.practice

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import com.hust.hanpath.ui.components.SpeakButton
import com.hust.hanpath.ui.components.ExpandableSection
import com.hust.hanpath.domain.exam.Explanation
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.hust.hanpath.domain.exam.DialogContext
import com.hust.hanpath.domain.exam.MissingPart
import com.hust.hanpath.ui.components.RowDivider
import com.hust.hanpath.ui.components.RowGroup
import com.hust.hanpath.ui.components.Sticker
import com.hust.hanpath.ui.components.StickerSize
import com.hust.hanpath.ui.components.Tag
import com.hust.hanpath.ui.components.examSkillRes
import com.hust.hanpath.ui.components.examSkillSticker
import com.hust.hanpath.ui.components.FeedbackBanner
import com.hust.hanpath.ui.components.neoBox
import com.hust.hanpath.ui.theme.HanPathShapes
import com.hust.hanpath.ui.components.MascotPose
import com.hust.hanpath.ui.components.starsFor
import com.hust.hanpath.ui.components.resultTitle
import com.hust.hanpath.ui.components.ResultHero
import com.hust.hanpath.ui.preview.PreviewSurface
import com.hust.hanpath.ui.preview.HanPathPreviews
import com.hust.hanpath.ui.components.correctAnswerText
import com.hust.hanpath.ui.components.promptText
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hust.hanpath.R
import com.hust.hanpath.domain.exam.ExamQuestion
import com.hust.hanpath.ui.AppViewModelProvider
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
import com.hust.hanpath.ui.theme.HanPathTheme
import com.hust.hanpath.ui.theme.HanziStyle
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.activity.compose.BackHandler
import com.hust.hanpath.ui.components.LeaveGuardDialog
import com.hust.hanpath.ui.components.LoadErrorBox

@Composable
fun ExamRoute(
    onBack: () -> Unit,
    viewModel: ExamViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ExamScreen(
        state = state,
        onBack = onBack,
        events = ExamEvents(
            onChoose = viewModel::choose,
            onTrueFalse = viewModel::answerTrueFalse,
            onAddToken = viewModel::addToken,
            onRemoveToken = viewModel::removeToken,
            onType = viewModel::type,
            onCheck = viewModel::check,
            onNext = viewModel::next,
            onRetry = viewModel::start,
            onSkipListening = viewModel::skipListening
        )
    )
}

/** Các sự kiện người dùng gửi lên ViewModel, gom lại cho gọn tham số. */
data class ExamEvents(
    val onChoose: (Int) -> Unit = {},
    val onTrueFalse: (Boolean) -> Unit = {},
    val onAddToken: (Int) -> Unit = {},
    val onRemoveToken: (Int) -> Unit = {},
    val onType: (String) -> Unit = {},
    val onCheck: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onSkipListening: () -> Unit = {}
)

@Composable
fun ExamScreen(state: ExamUiState, onBack: () -> Unit, events: ExamEvents) {
    // Đang làm dở mà bấm quay lại (nút trên thanh tiêu đề hoặc cử chỉ vuốt): hỏi trước, vì lượt chưa xong thì không lưu.
    var confirmLeave by rememberSaveable { mutableStateOf(false) }
    val tryBack = { if (state.hasUnsavedWork) confirmLeave = true else onBack() }
    BackHandler(enabled = state.hasUnsavedWork) { confirmLeave = true }
    if (confirmLeave) {
        LeaveGuardDialog(
            title = stringResource(R.string.guard_thoat_de),
            body = stringResource(R.string.guard_noi_dung, state.results.size, state.questions.size),
            onStay = { confirmLeave = false },
            onLeave = { confirmLeave = false; onBack() }
        )
    }
    Scaffold(
        topBar = {
            HanPathTopBar(
                if (state.isMixed) stringResource(R.string.practice_de_tong_hop) else state.title.ifBlank { stringResource(R.string.common_luyen_de) },
                tryBack
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val width = Modifier.widthIn(max = 640.dp).fillMaxWidth()
            when {
                state.isLoading -> LoadingBox()
                state.loadError -> LoadErrorBox(onRetry = events.onRetry, onBack = onBack)
                state.questions.isEmpty() -> MessageBox(stringResource(R.string.exam_chua_co_cau_hoi), stringResource(R.string.exam_dang_de_nay_chua_co), actionLabel = stringResource(R.string.common_quay_lai), onAction = onBack, pose = MascotPose.OOPS)
                state.finished -> ExamResult(state, onRetry = events.onRetry, onBack = onBack, modifier = width)
                else -> ExamQuestionView(state, events, width)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExamQuestionView(state: ExamUiState, events: ExamEvents, modifier: Modifier) {
    val q = state.current ?: return
    val skill = state.currentSkill
    val player = LocalSpeechPlayer.current
    val noSpeech = remember { MutableStateFlow<String?>(null) }
    val speakingId by (player?.speakingId ?: noSpeech).collectAsStateWithLifecycle()
    val answered = state.result != null
    val dialog = (q as? ExamQuestion.MultipleChoice)?.dialog
    // Câu đầu tiên của một đoạn hội thoại mới trong lượt (đoạn được giữ liền mạch, xem ExamRound).
    val previousGroup = ((state.questions.getOrNull(state.index - 1)) as? ExamQuestion.MultipleChoice)?.dialog?.groupId
    val startsDialog = dialog != null && previousGroup != dialog.groupId

    // Bài nghe tự đọc một lần khi câu hiện ra. Đoạn hội thoại chỉ tự đọc ở câu đầu của đoạn;
    // phần Đọc không tự phát (có nút nghe nếu muốn).
    LaunchedEffect(q.id) {
        when {
            q is ExamQuestion.MultipleChoice && q.script.isNotEmpty() ->
                if (dialog == null || startsDialog) player?.speakLines(q.script.mapIndexed { i, l -> "${q.id}#$i" to l.zh })
            skill == "doc" -> Unit
            q.audio != null -> player?.speak(q.audio!!, id = q.id)
        }
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (state.isMixed && skill != null) {
                Tag(stringResource(R.string.exam_phan_x, stringResource(examSkillRes(skill))), background = MaterialTheme.colorScheme.surface)
                Spacer(Modifier.width(8.dp))
            }
            Text(stringResource(R.string.common_cau_x, state.index + 1, state.questions.size), style = MaterialTheme.typography.labelLarge)
        }
        NeoProgressBar((state.index + 1) / state.questions.size.toFloat())

        if (q is ExamQuestion.MultipleChoice && dialog != null) {
            DialogCard(q, dialog, answered, speakingId, onReplay = {
                player?.speakLines(q.script.mapIndexed { i, l -> "${q.id}#$i" to l.zh })
            })
        }

        NeoCard {
            // Câu hỏi thuộc đoạn hội thoại: khung đoạn phía trên đã nói rõ dạng bài, không nhắc lại đề.
            if (dialog == null) {
                Text(q.promptText(), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
            }

            if (q is ExamQuestion.MultipleChoice && q.script.isNotEmpty() && dialog == null) {
                NeoButton(stringResource(R.string.exam_nghe_hoi_thoai), onClick = {
                    player?.speakLines(q.script.mapIndexed { i, l -> "${q.id}#$i" to l.zh })
                }, kind = NeoButtonKind.SECONDARY, icon = R.drawable.ic_volume)
                if (answered) Script(q, speakingId)
            } else if (q.audio != null && dialog == null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeoButton(
                        stringResource(if (skill == "doc") R.string.exam_nghe_cau_hoi else R.string.exam_nghe),
                        onClick = { player?.speak(q.audio!!, id = q.id) }, kind = NeoButtonKind.SECONDARY, icon = R.drawable.ic_volume
                    )
                    NeoButton(stringResource(R.string.exam_nghe_cham), onClick = { player?.speak(q.audio!!, slow = true, id = q.id) }, kind = NeoButtonKind.SECONDARY, icon = R.drawable.ic_slow)
                }
            }

            when (q) {
                is ExamQuestion.MultipleChoice -> {
                    q.passage?.let { Text(it, style = HanziStyle.body, modifier = Modifier.padding(top = 8.dp)) }
                    val part = q.missingPart
                    if (part != null && q.stem != null) {
                        MissingPartStem(q.stem, part, revealed = answered, modifier = Modifier.padding(top = 8.dp))
                    } else {
                        q.stem?.let { Text(it, style = HanziStyle.medium, modifier = Modifier.padding(top = 8.dp)) }
                    }
                    // Pinyin, nghĩa của câu hỏi: hiện sau khi trả lời, hoặc ngay từ đầu với dạng chữ thiếu bộ phận
                    // (ở dạng đó pinyin là gợi ý cần có, không phải đáp án).
                    if (answered || part != null) q.stemPinyin?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    if (answered) q.stemTranslation?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        q.options.forEachIndexed { i, opt ->
                            OptionButton(
                                badge = "ABCDEF".getOrNull(i)?.toString(),
                                text = opt,
                                isHanzi = true,
                                state = when {
                                    !answered -> OptionState.IDLE
                                    i == q.answer -> OptionState.CORRECT
                                    i == state.choice -> OptionState.WRONG
                                    else -> OptionState.DIMMED
                                },
                                enabled = !answered,
                                onClick = { events.onChoose(i) }
                            )
                        }
                    }
                }
                is ExamQuestion.TrueFalse -> {
                    Text(q.text, style = HanziStyle.medium, modifier = Modifier.padding(vertical = 8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        listOf(true to stringResource(R.string.exam_giong_cau_nghe), false to stringResource(R.string.exam_khac_cau_nghe)).forEach { (value, label) ->
                            OptionButton(
                                text = label,
                                state = when {
                                    !answered -> OptionState.IDLE
                                    value == q.answer -> OptionState.CORRECT
                                    value == state.bool -> OptionState.WRONG
                                    else -> OptionState.DIMMED
                                },
                                enabled = !answered,
                                onClick = { events.onTrueFalse(value) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                is ExamQuestion.Order -> {
                    Text(stringResource(R.string.exam_cau_cua_ban), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .border(2.dp, HanPathTheme.colors.line, HanPathShapes.input)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.ordered.forEach { idx ->
                            TokenChip(q.tokens[idx], selected = true) { events.onRemoveToken(idx) }
                        }
                        if (q.ending.isNotEmpty() && state.ordered.size == q.tokens.size) {
                            Text(q.ending, style = HanziStyle.medium)
                        }
                    }
                    Text(stringResource(R.string.exam_bam_tu_de_xep_vao), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        q.tokens.forEachIndexed { idx, token ->
                            if (idx !in state.ordered) TokenChip(token, selected = false) { events.onAddToken(idx) }
                        }
                    }
                }
                is ExamQuestion.Type -> {
                    Text(q.stem, style = HanziStyle.medium, modifier = Modifier.padding(top = 8.dp))
                    // Câu có chỗ trống "（ ）" thì pinyin nằm riêng: phải hiện ngay, đó là đề bài.
                    q.stemPinyin?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
                    Spacer(Modifier.height(8.dp))
                    // TextField + KeyboardOptions (Bài 5): bấm "Xong" trên bàn phím là kiểm tra.
                    OutlinedTextField(
                        shape = HanPathShapes.input,
                        value = state.typed,
                        onValueChange = events.onType,
                        label = { Text(stringResource(R.string.exam_go_chu_han)) },
                        singleLine = true,
                        enabled = !answered,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, autoCorrectEnabled = false),
                        keyboardActions = KeyboardActions(onDone = { if (state.canCheck) events.onCheck() }),
                        textStyle = HanziStyle.medium,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            AnimatedVisibility(answered) {
                val ok = state.result == true
                // Lời giải dài được tách ra: ý chính trong dải phản hồi, câu mẫu bên dưới,
                // nghĩa từng từ gập lại (bấm mới mở) để thẻ không thành một khối chữ.
                val explanation = remember(q.id) { Explanation.parse(q.explain) }
                val answer = correctAnswerText(q)
                Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FeedbackBanner(
                        ok = ok,
                        message = if (ok) stringResource(R.string.exam_dung_roi) else stringResource(R.string.exam_chua_dung_dap_an, answer),
                        // Khi sai, dòng trên đã ghi đáp án: lời giải bỏ phần nhắc lại đáp án ở đầu (vd. "Từ đúng: 迟到").
                        detail = explanation.leadAfter(if (ok) null else answer).ifBlank { null }
                    )
                    ExplainDetails(explanation, key = q.id)
                }
            }
        }

        if (!answered && (q is ExamQuestion.Order || q is ExamQuestion.Type)) {
            NeoButton(stringResource(R.string.exam_kiem_tra), onClick = events.onCheck, enabled = state.canCheck, modifier = Modifier.fillMaxWidth())
        }
        // Ở chỗ phải giữ im lặng: bỏ câu nghe 15 phút, không tính điểm (âm thanh không là con đường duy nhất).
        if (!answered && state.isListening) {
            TextButton(onClick = events.onSkipListening, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(stringResource(R.string.listen_khong_nghe_duoc))
            }
        }
        if (answered) {
            NeoButton(
                if (state.index + 1 < state.questions.size) stringResource(R.string.common_cau_tiep) else stringResource(R.string.common_xem_ket_qua),
                onClick = events.onNext,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Khung đoạn hội thoại, đặt trên câu hỏi: tên tình huống, câu thứ mấy của đoạn, nút nghe lại.
 * Sau khi trả lời thì hiện lời thoại, tô dòng chứa đáp án.
 */
@Composable
private fun DialogCard(
    q: ExamQuestion.MultipleChoice,
    dialog: DialogContext,
    answered: Boolean,
    speakingId: String?,
    onReplay: () -> Unit
) {
    NeoCard(background = HanPathTheme.colors.highlightSoft, shadow = 0.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Sticker(R.drawable.st_listen, size = StickerSize.ROW)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                if (dialog.title.isNotBlank()) Text(dialog.title, style = MaterialTheme.typography.titleMedium)
                if (dialog.scene.isNotBlank()) {
                    Text(dialog.scene, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.exam_cau_x_cua_doan, dialog.position, dialog.size),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        NeoButton(stringResource(R.string.exam_nghe_lai_doan), onClick = onReplay, kind = NeoButtonKind.SECONDARY, icon = R.drawable.ic_volume)
        if (answered) Script(q, speakingId)
    }
}

/** Câu mẫu (chữ Hán, pinyin, nút nghe) và nghĩa từng từ dạng ô nhỏ, gập lại mặc định. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExplainDetails(e: Explanation, key: String, initiallyOpen: Boolean = false) {
    if (e.sentence == null && e.glosses.isEmpty()) return
    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        e.sentence?.let { sentence ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(sentence, style = HanziStyle.body)
                    e.sentencePinyin?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                SpeakButton(sentence, isWord = false)
            }
        }
        if (e.glosses.isNotEmpty()) {
            ExpandableSection(
                title = stringResource(R.string.exam_nghia_tung_tu),
                meta = stringResource(R.string.exam_x_tu, e.glosses.size),
                key = "gloss-$key",
                initiallyExpanded = initiallyOpen
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    e.glosses.forEach { GlossChip(it) }
                }
            }
        }
    }
}

/** Một từ trong câu: chữ Hán ở trên, nghĩa ngắn ở dưới. */
@Composable
private fun GlossChip(g: Explanation.Gloss) {
    Column(
        Modifier
            .widthIn(max = 180.dp)
            .clip(HanPathShapes.input)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .semantics(mergeDescendants = true) { }
    ) {
        Text(g.word, style = HanziStyle.body.copy(fontSize = 18.sp, lineHeight = 24.sp))
        Text(g.shortMeaning, style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** Lời thoại sau khi trả lời: dòng đang đọc tô vàng, dòng chứa đáp án tô xanh nhạt. */
@Composable
private fun Script(q: ExamQuestion.MultipleChoice, speakingId: String?) {
    Text(stringResource(R.string.exam_loi_thoai), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 12.dp))
    q.script.forEachIndexed { i, line ->
        val active = speakingId == "${q.id}#$i"
        val key = q.answerLine == i
        val bg = when {
            active -> HanPathTheme.colors.highlight
            key -> HanPathTheme.colors.okSoft
            else -> androidx.compose.ui.graphics.Color.Transparent
        }
        val fg = MaterialTheme.colorScheme.onSurface
        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .clip(HanPathShapes.input)
                .background(bg)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text("${line.speaker}: ${line.zh}", style = HanziStyle.body, color = fg)
            Text(line.py, style = MaterialTheme.typography.bodySmall, color = if (active) fg else MaterialTheme.colorScheme.onSurfaceVariant)
            Text(line.vi, style = MaterialTheme.typography.bodySmall, color = if (active) fg else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Dạng chữ thiếu bộ phận: in câu, nhưng chữ được hỏi chỉ hiện phần còn lại cạnh một ô trống nét đứt.
 * Trả lời xong thì ô đó hiện chữ đầy đủ. Không in cả câu ra trước (sẽ lộ đáp án).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MissingPartStem(stem: String, part: MissingPart, revealed: Boolean, modifier: Modifier = Modifier) {
    val chars = stem.codePoints().toArray().map { String(Character.toChars(it)) }
    // TalkBack đọc cả câu, riêng chữ bị che đọc thành "(chữ bị che, chỉ còn phần …)".
    val hidden = stringResource(R.string.exam_chu_thieu_bo_phan, part.shown)
    val description = if (revealed) stem else chars.mapIndexed { i, c -> if (i == part.mark) " ($hidden) " else c }.joinToString("")
    val colors = HanPathTheme.colors
    FlowRow(
        modifier.clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.Center
    ) {
        chars.forEachIndexed { i, c ->
            if (i != part.mark) {
                Text(c, style = HanziStyle.large)
            } else {
                Row(
                    Modifier
                        .padding(horizontal = 4.dp)
                        .clip(HanPathShapes.input)
                        .background(if (revealed) colors.okSoft else colors.highlightSoft)
                        .dashedBorder(colors.line, HanPathShapes.input)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (revealed) {
                        Text(part.full, style = HanziStyle.large)
                    } else {
                        Text("?", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(4.dp))
                        Text(part.shown, style = HanziStyle.large)
                    }
                }
            }
        }
    }
}

/** Viền nét đứt cho ô "còn thiếu". */
private fun Modifier.dashedBorder(color: androidx.compose.ui.graphics.Color, shape: androidx.compose.ui.graphics.Shape): Modifier =
    this.drawBehind {
        val outline = shape.createOutline(size, layoutDirection, this)
        drawOutline(
            outline,
            color,
            style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
        )
    }

@Composable
private fun TokenChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text,
        style = HanziStyle.body,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .neoBox(
                if (selected) HanPathTheme.colors.highlight else MaterialTheme.colorScheme.surface,
                HanPathTheme.colors.line,
                shadow = if (selected) 0.dp else 2.dp,
                shape = HanPathShapes.control
            )
            .clickable(role = Role.Button, onClickLabel = if (selected) stringResource(R.string.exam_bo, text) else stringResource(R.string.exam_them, text), onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    )
}

@Composable
private fun ExamResult(state: ExamUiState, onRetry: () -> Unit, onBack: () -> Unit, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val total = state.graded
        val stars = starsFor(state.correct, total)
        val lines = buildList {
            if (total > 0) add(stringResource(R.string.common_x_cau_dung, state.correct, total))
            if (state.skipped > 0) add(stringResource(R.string.listen_bo_qua_x_cau, state.skipped))
            if (total > 0) add(stringResource(R.string.exam_ket_qua_da_duoc_luu))
        }
        ResultHero(
            passed = total > 0 && state.correct * 5 >= total * 4,
            stars = stars,
            title = resultTitle(stars),
            subtitle = lines.joinToString("\n")
        )
        if (state.isMixed) {
            Text(stringResource(R.string.exam_diem_theo_phan), style = MaterialTheme.typography.titleMedium)
            RowGroup {
                state.scoreBySkill.forEachIndexed { i, (skill, ok, total) ->
                    if (i > 0) RowDivider()
                    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Sticker(examSkillSticker(skill), size = StickerSize.SECTION)
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(examSkillRes(skill)), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Text(stringResource(R.string.common_x_tren_y, ok, total), style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"))
                    }
                }
            }
        }
        if (state.wrong.isNotEmpty()) {
            Text(stringResource(R.string.exam_xem_lai_cau_sai), style = MaterialTheme.typography.titleMedium)
            state.wrong.forEach { q ->
                NeoCard(shadow = 0.dp, background = HanPathTheme.colors.badSoft) {
                    val stem = when (q) {
                        is ExamQuestion.MultipleChoice -> q.missingPart?.let { q.stem } ?: q.stem ?: q.audio ?: q.promptText()
                        is ExamQuestion.TrueFalse -> q.text
                        is ExamQuestion.Order -> q.tokens.joinToString(" / ")
                        is ExamQuestion.Type -> listOfNotNull(q.stem, q.stemPinyin).joinToString("\n")
                    }
                    Text(stem, style = HanziStyle.body)
                    Text(stringResource(R.string.exam_dap_an, correctAnswerText(q)), style = MaterialTheme.typography.titleSmall)
                    val e = remember(q.id) { Explanation.parse(q.explain) }
                    if (e.lead.isNotBlank()) Text(e.lead, style = MaterialTheme.typography.bodySmall)
                    e.sentence?.let { Text(listOfNotNull(it, e.sentencePinyin).joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
        NeoButton(stringResource(R.string.exam_lam_luot_moi), onRetry, Modifier.fillMaxWidth())
        NeoButton(stringResource(R.string.exam_ve_danh_sach_de), onBack, Modifier.fillMaxWidth(), kind = NeoButtonKind.SECONDARY)
    }
}

@HanPathPreviews
@Composable
internal fun ExamPreview() {
    PreviewSurface {
        ExamScreen(
            state = ExamUiState(
                level = 1, setKey = "doc-dien-tu", title = "Chọn từ điền vào câu", isLoading = false,
                questions = listOf(
                    ExamQuestion.MultipleChoice(
                        id = "q1", prompt = "Chọn từ điền vào chỗ trống",
                        explain = "喝 (uống) đi với đồ uống như 牛奶: “Tôi muốn uống một cốc sữa.”", audio = null,
                        stem = "我想（ ）一杯牛奶。", stemPinyin = "Wǒ xiǎng ( ) yì bēi niúnǎi.", passage = null, script = emptyList(),
                        options = listOf("里", "怎么", "喝", "漂亮"), answer = 2
                    )
                ),
                skills = listOf("doc")
            ),
            onBack = {}, events = ExamEvents()
        )
    }
}

/** Đề tổng hợp, phần Nghe: câu thứ hai của một đoạn hội thoại, đã trả lời (thấy lời thoại, dòng chứa đáp án). */
@HanPathPreviews
@Composable
internal fun ExamDialogPreview() {
    val script = listOf(
        com.hust.hanpath.domain.exam.DialogLine("男", "不好意思，请问这儿离地铁站远吗？", "Bù hǎoyìsi, qǐngwèn zhèr lí dìtiězhàn yuǎn ma?", "Xin lỗi, ở đây cách ga tàu điện ngầm có xa không?"),
        com.hust.hanpath.domain.exam.DialogLine("女", "不太远，走路10分钟就到了。", "Bú tài yuǎn, zǒulù shí fēnzhōng jiù dào le.", "Không xa lắm, đi bộ 10 phút là đến."),
        com.hust.hanpath.domain.exam.DialogLine("男", "地铁站在哪儿？", "Dìtiězhàn zài nǎr?", "Ga tàu điện ngầm ở đâu?"),
        com.hust.hanpath.domain.exam.DialogLine("女", "在商场旁边。", "Zài shāngchǎng pángbiān.", "Ở bên cạnh trung tâm thương mại.")
    )
    val dialog = DialogContext("l2-01", "Tìm ga tàu điện ngầm", "Một du khách hỏi đường một người phụ nữ trên phố", 2, 4)
    fun q(id: String, pos: Int) = ExamQuestion.MultipleChoice(
        id = id, prompt = "Nghe hội thoại, trả lời câu hỏi", explain = "Dòng 4 nói 地铁站在商场旁边.", audio = null,
        stem = "地铁站在哪儿？", stemPinyin = "Dìtiězhàn zài nǎr?", passage = null, script = script,
        options = listOf("商场旁边", "商场里面", "饭馆前面"), answer = 0,
        stemTranslation = "Ga tàu điện ngầm ở đâu?", dialog = dialog.copy(position = pos), answerLine = 3
    )
    PreviewSurface {
        ExamScreen(
            state = ExamUiState(
                level = 2, setKey = com.hust.hanpath.domain.exam.ExamRound.MIXED_KEY, isLoading = false,
                questions = listOf(q("a", 1), q("b", 2), q("c", 3)), skills = listOf("nghe", "nghe", "nghe"),
                index = 1, choice = 0, result = true, correct = 2, results = listOf(true, true)
            ),
            onBack = {}, events = ExamEvents()
        )
    }
}

/** Dạng chữ thiếu bộ phận (HSK 2): chữ 妈 chỉ hiện 马 cạnh ô trống, chưa lộ đáp án. */
@HanPathPreviews
@Composable
internal fun ExamPartPreview() {
    PreviewSurface {
        ExamScreen(
            state = ExamUiState(
                level = 2, setKey = "viet-bo-phan", title = "Chọn bộ phận còn thiếu", isLoading = false,
                questions = listOf(
                    ExamQuestion.MultipleChoice(
                        id = "p1", prompt = "Chữ được đánh dấu còn thiếu một bộ phận — chọn bộ phận đúng", explain = "", audio = null,
                        stem = "妈妈", stemPinyin = "māma", passage = null, script = emptyList(),
                        options = listOf("口", "木", "讠", "女"), answer = 3, missingPart = MissingPart(0, "马", "妈")
                    )
                ),
                skills = listOf("viet")
            ),
            onBack = {}, events = ExamEvents()
        )
    }
}

/** Kết quả đề tổng hợp: điểm theo từng phần thi. */
@HanPathPreviews
@Composable
internal fun ExamMixedResultPreview() {
    val q = ExamQuestion.TrueFalse("t", "", "", "你好", "你好", true)
    PreviewSurface {
        ExamScreen(
            state = ExamUiState(
                level = 1, setKey = com.hust.hanpath.domain.exam.ExamRound.MIXED_KEY, isLoading = false,
                questions = List(6) { q.copy(id = "t$it") }, skills = listOf("nghe", "nghe", "doc", "doc", "viet", "viet"),
                results = listOf(true, true, true, false, true, true), correct = 5, finished = true
            ),
            onBack = {}, events = ExamEvents()
        )
    }
}

/** Câu sai có lời giải dài: dải phản hồi chỉ giữ ý chính, câu mẫu tách riêng, nghĩa từng từ gập lại. */
@HanPathPreviews
@Composable
internal fun ExamExplainPreview() {
    val why = "Từ đúng: 迟到 (chí dào) — đến muộn. Câu: 立刻走，否则你会迟到。 — lì kè zǒu fǒu zé nǐ huì chí dào. " +
        "Nghĩa từng từ: 立刻: ngay lập tức, lập tức · 走: đi, bước · 否则: nếu không thì, nếu không · 你: bạn · 会: biết, sẽ · 迟到: đến muộn."
    val q = ExamQuestion.MultipleChoice(
        id = "e1", prompt = "Chọn từ điền vào chỗ trống", explain = why, audio = null,
        stem = "立刻走，否则你会（　）。", stemPinyin = null, passage = null, script = emptyList(),
        options = listOf("迟到", "回答", "认为", "照顾"), answer = 0
    )
    PreviewSurface {
        Column {
            ExamScreen(
                state = ExamUiState(
                    level = 3, setKey = "doc-dien-tu", title = "Chọn từ điền vào câu", isLoading = false,
                    questions = listOf(q), skills = listOf("doc"), choice = 2, result = false, wrong = listOf(q), results = listOf(false)
                ),
                onBack = {}, events = ExamEvents()
            )
        }
    }
}

/** Phần nghĩa từng từ khi đã mở. */
@HanPathPreviews
@Composable
internal fun ExplainOpenPreview() {
    PreviewSurface {
        Column(Modifier.padding(16.dp)) {
            ExplainDetails(
                Explanation.parse("Câu: 我星期天在家。 — wǒ Xīng qī tiān zài jiā. Nghĩa từng từ: 我: tôi · 星期天: Chủ Nhật · 在家: ở nhà, (tại nơi làm việc) có mặt."),
                key = "p", initiallyOpen = true
            )
        }
    }
}

/** Câu nghe: đề viết gọn, nút "Phát lại" / "Phát chậm" và lối "Không nghe được lúc này" (review 1.7). */
@HanPathPreviews
@Composable
internal fun ExamListeningPreview() {
    PreviewSurface {
        ExamScreen(
            state = ExamUiState(
                level = 1, setKey = com.hust.hanpath.domain.exam.ExamRound.MIXED_KEY, isLoading = false,
                questions = listOf(
                    ExamQuestion.MultipleChoice(
                        id = "n1", prompt = "Nghe và chọn từ bạn nghe được", explain = "", audio = "回来",
                        stem = null, stemPinyin = null, passage = null, script = emptyList(),
                        options = listOf("那儿", "汉语", "学生", "回来"), answer = 3
                    )
                ),
                skills = listOf("nghe")
            ),
            onBack = {}, events = ExamEvents()
        )
    }
}
