package com.hust.hanpath.ui.practice

import com.hust.hanpath.ui.components.LoadErrorBox
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hust.hanpath.R
import com.hust.hanpath.data.local.ExamResultEntity
import com.hust.hanpath.domain.curriculum.Curriculum
import com.hust.hanpath.domain.exam.ExamRound
import com.hust.hanpath.domain.model.ExamSet
import com.hust.hanpath.domain.model.Reading
import com.hust.hanpath.ui.AppViewModelProvider
import com.hust.hanpath.ui.components.LoadingBox
import com.hust.hanpath.ui.components.MascotPose
import com.hust.hanpath.ui.components.MessageBox
import com.hust.hanpath.ui.components.NavRow
import com.hust.hanpath.ui.components.NeoButton
import com.hust.hanpath.ui.components.NeoCard
import com.hust.hanpath.ui.components.RowDivider
import com.hust.hanpath.ui.components.RowGroup
import com.hust.hanpath.ui.components.ScreenTitle
import com.hust.hanpath.ui.components.SectionTitle
import com.hust.hanpath.ui.components.SegmentedTabs
import com.hust.hanpath.ui.components.Sticker
import com.hust.hanpath.ui.components.StickerSize
import com.hust.hanpath.ui.components.Tag
import com.hust.hanpath.ui.components.examSkillRes
import com.hust.hanpath.ui.components.examSkillSticker
import com.hust.hanpath.ui.components.examSetShortTitle
import com.hust.hanpath.ui.components.levelName
import com.hust.hanpath.ui.preview.HanPathPreviews
import com.hust.hanpath.ui.preview.PreviewSurface
import com.hust.hanpath.ui.theme.HanPathTheme

/** Số bài đọc hiện sẵn trước khi bấm "Xem cả". */
private const val READINGS_PREVIEW = 4

@Composable
fun PracticeRoute(
    onOpenExam: (Int, String) -> Unit,
    onOpenReading: (String) -> Unit,
    viewModel: PracticeViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    PracticeScreen(state, viewModel::selectLevel, onOpenExam, onOpenReading, onRetry = viewModel::retry)
}

/**
 * Luyện thi theo cấp, xếp như đề HSK thật:
 * đề tổng hợp ở trên cùng (việc chính, nút cam duy nhất), rồi từng phần thi Nghe → Đọc → Viết,
 * mỗi phần là một khung gồm các dạng đề; cuối cùng là bài đọc phân cấp.
 * Chỉ còn một hàng chọn cấp, không còn hai hàng tab chồng nhau.
 */
@Composable
fun PracticeScreen(
    state: PracticeUiState,
    onSelectLevel: (Int) -> Unit,
    onOpenExam: (Int, String) -> Unit,
    onOpenReading: (String) -> Unit,
    modifier: Modifier = Modifier,
    onRetry: () -> Unit = {}
) {
    var showAllReadings by rememberSaveable(state.level) { mutableStateOf(false) }
    Column(modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        // Phần đầu cùng cột 640dp với nội dung bên dưới, để trên máy tính bảng tiêu đề không lệch sang trái.
        Column(
            Modifier.widthIn(max = 640.dp + 32.dp).fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ScreenTitle(stringResource(R.string.practice_luyen_thi))
            SegmentedTabs(
                options = Curriculum.LEVELS.map { levelName(it) },
                selected = Curriculum.LEVELS.indexOf(state.level),
                onSelect = { onSelectLevel(Curriculum.LEVELS[it]) }
            )
        }
        when {
            state.isLoading -> LoadingBox()
            state.loadError -> LoadErrorBox(onRetry = onRetry, onBack = null)
            state.isEmpty -> MessageBox(
                stringResource(R.string.practice_chua_co_de),
                stringResource(R.string.practice_cap_nay_chua_co_dang),
                pose = MascotPose.READ
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                val column = Modifier.widthIn(max = 640.dp).fillMaxWidth()
                if (state.sections.isNotEmpty()) {
                    item(key = "mixed") {
                        MixedExamCard(state.mixedCount, state.mixedBest, onStart = { onOpenExam(state.level, ExamRound.MIXED_KEY) }, modifier = column)
                    }
                }
                state.sections.forEach { section ->
                    item(key = "section-${section.skill}") {
                        Column(column) {
                            SectionTitle(
                                stringResource(examSkillRes(section.skill)),
                                sticker = examSkillSticker(section.skill),
                                meta = stringResource(R.string.practice_x_dang, section.sets.size)
                            )
                            Spacer(Modifier.height(8.dp))
                            RowGroup {
                                section.sets.forEachIndexed { i, card ->
                                    if (i > 0) RowDivider()
                                    ExamSetRow(card, onClick = { onOpenExam(state.level, card.set.key) })
                                }
                            }
                        }
                    }
                }
                if (state.readings.isNotEmpty()) {
                    item(key = "readings") {
                        val shown = if (showAllReadings) state.readings else state.readings.take(READINGS_PREVIEW)
                        Column(column) {
                            SectionTitle(
                                stringResource(R.string.practice_bai_doc_phan_cap),
                                sticker = R.drawable.st_book,
                                meta = stringResource(R.string.practice_x_bai, state.readings.size)
                            )
                            Spacer(Modifier.height(8.dp))
                            RowGroup {
                                shown.forEachIndexed { i, r ->
                                    if (i > 0) RowDivider()
                                    ReadingRow(r, onClick = { onOpenReading(r.id) })
                                }
                                if (state.readings.size > READINGS_PREVIEW) {
                                    RowDivider()
                                    // Dòng mở rộng phải trông bấm được (audit 1.6): chữ tím + mũi tên quay khi mở.
                                    val rotation by animateFloatAsState(if (showAllReadings) 180f else 0f, label = "expand")
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .clickable(role = Role.Button, onClick = { showAllReadings = !showAllReadings })
                                            .padding(horizontal = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            if (showAllReadings) stringResource(R.string.practice_thu_gon)
                                            else stringResource(R.string.practice_xem_ca_x_bai, state.readings.size),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Icon(
                                            painterResource(R.drawable.ic_expand_more),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = rotation }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                item(key = "note") {
                    Text(
                        stringResource(R.string.practice_moi_luot_10_cau_ngau),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = column
                    )
                }
            }
        }
    }
}

/** Đề tổng hợp: việc chính của màn, nên là khối màu duy nhất và chứa nút cam duy nhất. */
@Composable
private fun MixedExamCard(count: Int, best: ExamResultEntity?, onStart: () -> Unit, modifier: Modifier) {
    val ink = MaterialTheme.colorScheme.onPrimaryContainer
    NeoCard(modifier = modifier, background = MaterialTheme.colorScheme.primaryContainer) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Sticker(R.drawable.st_exam, size = StickerSize.HERO)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.practice_de_tong_hop), style = MaterialTheme.typography.headlineSmall, color = ink)
                Text(stringResource(R.string.practice_de_tong_hop_mo_ta, count), style = MaterialTheme.typography.bodyMedium, color = ink)
            }
        }
        if (best != null) {
            Spacer(Modifier.height(10.dp))
            Tag(
                stringResource(R.string.practice_tot_nhat_x, best.correct, best.total),
                background = MaterialTheme.colorScheme.surface,
                icon = R.drawable.ic_star_filled
            )
        }
        Spacer(Modifier.height(16.dp))
        NeoButton(stringResource(R.string.practice_lam_de_tong_hop), onStart, icon = R.drawable.ic_play, modifier = Modifier.fillMaxWidth())
    }
}

/**
 * Một dạng đề: tên ngắn (tiêu đề phần đã nói là Nghe/Đọc/Viết) và một dòng phụ gồm quy mô ngân hàng câu
 * cùng trạng thái. Không in mô tả dài ở đây; cách làm được ghi ngay trong từng câu hỏi.
 */
@Composable
private fun ExamSetRow(card: ExamSetCard, onClick: () -> Unit) {
    val set = card.set
    val size = if (set.groups > 0) stringResource(R.string.practice_x_doan_x_cau, set.groups, set.count)
    else stringResource(R.string.practice_cau_trong_ngan_hang, set.count)
    val best = card.best
    NavRow(
        title = examSetShortTitle(set.key, set.title),
        subtitle = if (best == null) stringResource(R.string.practice_meta_chua_lam, size) else size,
        onClick = onClick,
        onClickLabel = stringResource(R.string.practice_lam_de, set.title),
        trailing = if (best == null) null else {
            { Tag(stringResource(R.string.common_x_tren_y, best.correct, best.total), background = HanPathTheme.colors.ok, icon = R.drawable.ic_star_filled) }
        }
    )
}

@Composable
private fun ReadingRow(r: Reading, onClick: () -> Unit) {
    NavRow(
        title = "${r.title} · ${r.titlePinyin}",
        subtitle = stringResource(R.string.practice_chu_cau, r.charCount, r.sentences.size),
        onClick = onClick,
        onClickLabel = stringResource(R.string.practice_doc_bai, r.title)
    )
}

@HanPathPreviews
@Composable
internal fun PracticePreview() {
    PreviewSurface {
        PracticeScreen(
            state = PracticeViewModel.buildState(
                level = 1,
                sets = listOf(
                    ExamSet(1, "nghe-tu", "nghe", "Nghe từ, chọn chữ", "Nghe một từ, chọn chữ Hán đúng trong 4 lựa chọn.", 300),
                    ExamSet(1, "nghe-hoi-thoai", "nghe", "Nghe hội thoại, trả lời câu hỏi", "Nghe cả đoạn rồi trả lời các câu hỏi về nội dung.", 18, groups = 6),
                    ExamSet(1, "doc-dien-tu", "doc", "Chọn từ điền vào câu", "Chọn từ đúng cho chỗ trống.", 205),
                    ExamSet(1, "viet-sap-xep", "viet", "Sắp xếp từ thành câu", "Bấm các từ theo đúng thứ tự.", 158)
                ),
                readings = listOf("我的家" to "Wǒ de jiā", "我的朋友" to "Wǒ de péngyou", "去商店" to "Qù shāngdiàn", "天气" to "Tiānqì", "周末" to "Zhōumò", "生日" to "Shēngrì")
                    .mapIndexed { i, (t, py) -> Reading("r$i", 1, t, py, 40 + i * 6, emptyList()) },
                results = listOf(ExamResultEntity(level = 1, setKey = "nghe-tu", setTitle = "Nghe từ, chọn chữ", correct = 9, total = 10, takenAt = 0L))
            ),
            onSelectLevel = {}, onOpenExam = { _, _ -> }, onOpenReading = {}
        )
    }
}
