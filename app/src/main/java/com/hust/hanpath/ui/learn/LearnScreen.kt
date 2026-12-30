package com.hust.hanpath.ui.learn

import com.hust.hanpath.ui.components.levelNickname
import com.hust.hanpath.ui.components.levelSticker
import com.hust.hanpath.ui.components.levelTint
import com.hust.hanpath.ui.components.StarRow
import com.hust.hanpath.ui.components.ProgressRing
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hust.hanpath.R
import com.hust.hanpath.domain.curriculum.Curriculum
import com.hust.hanpath.ui.AppViewModelProvider
import com.hust.hanpath.ui.components.Entrance
import com.hust.hanpath.ui.components.MascotBubble
import com.hust.hanpath.ui.components.MascotPose
import com.hust.hanpath.ui.components.NeoCard
import com.hust.hanpath.ui.components.NeoProgressBar
import com.hust.hanpath.ui.components.ScreenTitle
import com.hust.hanpath.ui.components.SectionTitle
import com.hust.hanpath.ui.components.Sticker
import com.hust.hanpath.ui.components.StickerSize
import com.hust.hanpath.ui.components.Tag
import com.hust.hanpath.ui.components.LoadingBox
import com.hust.hanpath.ui.components.levelName
import com.hust.hanpath.ui.components.rememberEntranceState
import com.hust.hanpath.ui.components.starsFor
import com.hust.hanpath.ui.components.unitSticker
import com.hust.hanpath.ui.preview.HanPathPreviews
import com.hust.hanpath.ui.preview.PreviewSurface
import com.hust.hanpath.ui.preview.TabletPreview
import com.hust.hanpath.ui.theme.HanPathTheme

@Composable
fun LearnRoute(
    onOpenUnit: (Int) -> Unit,
    onOpenLevel: (Int) -> Unit,
    viewModel: LearnViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LearnScreen(state, onOpenUnit, onOpenLevel)
}

/**
 * Lộ trình HSK 1–3 vẽ thành một con đường: các bài nối nhau bằng một đường dọc, mỗi bài là một nút
 * (đã đạt / đang học / chưa mở). Bên dưới là từ vựng theo cấp HSK 1 → 7–9: lưới thẻ cấp có hình riêng.
 *
 * Cả màn là một LazyVerticalGrid + GridCells.Adaptive(150dp) (Bài 6.1): tiêu đề và con đường chiếm trọn
 * hàng (GridItemSpan(maxLineSpan)), còn thẻ cấp tự chia cột: điện thoại 2 cột, máy tính bảng 3–4 cột.
 * Nội dung rộng tối đa 640dp và nằm giữa trên màn rộng.
 */
@Composable
fun LearnScreen(
    state: LearnUiState,
    onOpenUnit: (Int) -> Unit,
    onOpenLevel: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val entrance = rememberEntranceState()
    val lastUnit = state.units.lastOrNull()?.unit
    val full: (LazyGridItemSpanScope.() -> GridItemSpan) = { GridItemSpan(maxLineSpan) }
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 150.dp),
            modifier = Modifier.widthIn(max = 672.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val column = Modifier.fillMaxWidth()
            item(key = "title", span = full) { ScreenTitle(stringResource(R.string.tab_learn), modifier = column) }
            item(key = "intro", span = full) {
                MascotBubble(MascotPose.READ, stringResource(R.string.learn_lo_trinh), modifier = column.padding(bottom = 8.dp), mascotSize = 84.dp) {
                    Text(
                        stringResource(R.string.learn_9_bai_giao_trinh_hsk),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (state.isLoading) {
                item(key = "loading", span = full) { LoadingBox(column.height(320.dp)) }
                return@LazyVerticalGrid
            }
            var order = 0
            Curriculum.CAPS.forEach { cap ->
                val units = state.units.filter { it.level == cap.level }
                if (units.isEmpty()) return@forEach
                item(key = "cap-${cap.level}", span = full) {
                    Column(column.padding(top = 8.dp, bottom = 12.dp)) {
                        SectionTitle(stringResource(R.string.learn_hsk, cap.level))
                        Text(cap.goal, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                items(units, key = { "unit-${it.unit}" }, span = { GridItemSpan(maxLineSpan) }) { unit ->
                    val index = order++
                    Entrance(entrance, "unit-${unit.unit}", index) {
                        PathStep(
                            unit = unit,
                            first = unit == units.first(),
                            last = unit == units.last() || unit.unit == lastUnit,
                            onClick = { onOpenUnit(unit.unit) },
                            modifier = column
                        )
                    }
                }
            }
            item(key = "vocab", span = full) {
                Column(column.padding(top = 8.dp, bottom = 12.dp)) {
                    SectionTitle(stringResource(R.string.learn_tu_vung_theo_cap))
                    Text(
                        stringResource(R.string.learn_moi_bai_15_tu_xep),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(state.levels, key = { "level-${it.level}" }) { level ->
                Entrance(entrance, "level-${level.level}", level.level - 1) {
                    LevelCard(level, onClick = { onOpenLevel(level.level) }, modifier = Modifier.padding(bottom = 12.dp))
                }
            }
        }
    }
}

/**
 * Một chặng trên con đường: cột trái là nút tròn và đường nối (nét liền tới bài đã mở, nét đứt tới bài còn khoá),
 * bên phải là thẻ bài học.
 */
@Composable
private fun PathStep(unit: UnitCardState, first: Boolean, last: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = HanPathTheme.colors
    val locked = unit.status == UnitStatus.LOCKED
    val line = colors.line
    Row(modifier.height(IntrinsicSize.Min)) {
        Box(
            Modifier
                .width(44.dp)
                .fillMaxHeight()
                .drawBehind {
                    val x = size.width / 2
                    val stroke = 2.5.dp.toPx()
                    val dash = if (locked) PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) else null
                    val nodeTop = 14.dp.toPx()
                    if (!first) drawLine(line, Offset(x, 0f), Offset(x, nodeTop), stroke, pathEffect = dash)
                    if (!last) drawLine(line, Offset(x, nodeTop + 40.dp.toPx()), Offset(x, size.height), stroke, pathEffect = dash)
                },
            contentAlignment = Alignment.TopCenter
        ) {
            PathNode(unit, Modifier.padding(top = 14.dp))
        }
        Spacer(Modifier.width(10.dp))
        NeoCard(
            modifier = Modifier.weight(1f).padding(bottom = 14.dp),
            onClick = if (locked) null else onClick,
            onClickLabel = stringResource(R.string.learn_mo_bai, unit.unit),
            background = when (unit.status) {
                UnitStatus.PASSED -> colors.okSoft
                UnitStatus.LOCKED -> MaterialTheme.colorScheme.surfaceVariant
                else -> MaterialTheme.colorScheme.surface
            }
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        unit.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (locked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    when (unit.status) {
                        UnitStatus.LOCKED -> Text(
                            stringResource(R.string.learn_dat_80_bai_de, unit.unit - 1),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        UnitStatus.PASSED -> StarRow(
                            starsFor((unit.bestScore * 100).toInt(), 100),
                            size = 22.dp,
                            description = stringResource(R.string.learn_dat, (unit.bestScore * 100).toInt())
                        )
                        UnitStatus.OPEN -> Tag(stringResource(R.string.learn_moi), background = MaterialTheme.colorScheme.surface)
                        UnitStatus.IN_PROGRESS -> Column {
                            Text(
                                stringResource(R.string.learn_dang_hoc_4, unit.stepsDone),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            NeoProgressBar(unit.stepsDone / 4f, label = stringResource(R.string.learn_tren_4_buoc, unit.stepsDone))
                        }
                    }
                }
                Spacer(Modifier.width(10.dp))
                Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                    Sticker(unitSticker(unit.unit), size = StickerSize.HERO, modifier = if (locked) Modifier.alpha(0.4f) else Modifier)
                }
            }
        }
    }
}

/** Nút tròn trên con đường: số bài, dấu tích khi đã đạt, ổ khoá khi chưa mở. Bài đang học tô cam. */
@Composable
private fun PathNode(unit: UnitCardState, modifier: Modifier = Modifier) {
    val colors = HanPathTheme.colors
    val bg = when (unit.status) {
        UnitStatus.PASSED -> colors.ok
        UnitStatus.IN_PROGRESS, UnitStatus.OPEN -> MaterialTheme.colorScheme.primary
        UnitStatus.LOCKED -> MaterialTheme.colorScheme.surfaceVariant
    }
    val status = when (unit.status) {
        UnitStatus.PASSED -> stringResource(R.string.learn_da_dat)
        UnitStatus.LOCKED -> stringResource(R.string.learn_chua_mo)
        else -> stringResource(R.string.learn_dang_mo)
    }
    Box(
        modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(bg)
            .border(2.dp, colors.line, CircleShape)
            .clearAndSetSemantics { contentDescription = "${unit.unit}: $status" },
        contentAlignment = Alignment.Center
    ) {
        when (unit.status) {
            UnitStatus.PASSED -> Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = colors.ink, modifier = Modifier.size(22.dp))
            UnitStatus.LOCKED -> Icon(painterResource(R.drawable.ic_lock), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            else -> Text("${unit.unit}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimary)
        }
    }
}

/**
 * Thẻ một cấp trong lưới: hình của cấp trên nền màu của cấp, tên chặng, vòng tiến độ.
 * Cả thẻ bấm được nên nổi lên (bóng cứng); đọc thành một câu cho TalkBack.
 */
@Composable
private fun LevelCard(level: LevelCardState, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val name = levelName(level.level)
    NeoCard(
        modifier = modifier,
        onClick = onClick,
        onClickLabel = stringResource(R.string.learn_mo, name),
        background = levelTint(level.level),
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Sticker(levelSticker(level.level), size = 60.dp)
            Spacer(Modifier.weight(1f))
            ProgressRing(
                progress = level.progress,
                label = stringResource(R.string.learn_x_tu_bai, level.learnedWords, level.totalWords, Curriculum.lessonCount(level.totalWords)),
                size = 48.dp
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(name, style = MaterialTheme.typography.titleMedium)
        Text(stringResource(levelNickname(level.level)), style = MaterialTheme.typography.bodyMedium)
        Text(
            stringResource(R.string.learn_x_tu_bai, level.learnedWords, level.totalWords, Curriculum.lessonCount(level.totalWords)),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private val previewLearnState = LearnUiState(
    units = listOf(
        UnitCardState(1, 1, "Làm quen, chào hỏi, gia đình", UnitStatus.PASSED, 0.9, 4),
        UnitCardState(2, 1, "Thời gian, nơi ở, sinh hoạt hằng ngày", UnitStatus.IN_PROGRESS, 0.0, 2),
        UnitCardState(3, 1, "Mua sắm, tiền bạc, đi lại", UnitStatus.LOCKED, 0.0, 0)
    ),
    levels = listOf(LevelCardState(1, 500, 120), LevelCardState(2, 772, 0), LevelCardState(7, 5636, 0))
)

@HanPathPreviews
@Composable
internal fun LearnPreview() {
    PreviewSurface { LearnScreen(previewLearnState, onOpenUnit = {}, onOpenLevel = {}) }
}

/** Màn rộng: cột nội dung nằm giữa, rộng tối đa 640dp. */
@TabletPreview
@Composable
internal fun LearnTabletPreview() {
    PreviewSurface { LearnScreen(previewLearnState, onOpenUnit = {}, onOpenLevel = {}) }
}
