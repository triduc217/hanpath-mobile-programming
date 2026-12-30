package com.hust.hanpath.ui.learn

import com.hust.hanpath.ui.components.LoadErrorBox
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hust.hanpath.R
import com.hust.hanpath.domain.curriculum.Curriculum
import com.hust.hanpath.domain.model.GrammarPoint
import com.hust.hanpath.domain.model.Word
import com.hust.hanpath.ui.AppViewModelProvider
import com.hust.hanpath.ui.components.Entrance
import com.hust.hanpath.ui.components.FloatingSticker
import com.hust.hanpath.ui.components.HanPathTopBar
import com.hust.hanpath.ui.components.LoadingBox
import com.hust.hanpath.ui.components.Mascot
import com.hust.hanpath.ui.components.MascotPose
import com.hust.hanpath.ui.components.NeoButton
import com.hust.hanpath.ui.components.NeoCard
import com.hust.hanpath.ui.components.ProgressRing
import com.hust.hanpath.ui.components.SegmentedTabs
import com.hust.hanpath.ui.components.StarRow
import com.hust.hanpath.ui.components.Sticker
import com.hust.hanpath.ui.components.Tag
import com.hust.hanpath.ui.components.levelName
import com.hust.hanpath.ui.components.levelNickname
import com.hust.hanpath.ui.components.levelSticker
import com.hust.hanpath.ui.components.levelTint
import com.hust.hanpath.ui.components.neoBox
import com.hust.hanpath.ui.components.rememberEntranceState
import com.hust.hanpath.ui.components.starsFor
import com.hust.hanpath.ui.preview.HanPathPreviews
import com.hust.hanpath.ui.preview.PreviewData
import com.hust.hanpath.ui.preview.PreviewSurface
import com.hust.hanpath.ui.theme.HanPathMotion
import com.hust.hanpath.ui.theme.HanPathTheme
import com.hust.hanpath.ui.theme.HanziStyle
import com.hust.hanpath.ui.theme.rememberReduceMotion

/** Số bài trong một chặng của lộ trình (giống "unit" nhỏ của Duolingo): chia 34 bài thành nhóm dễ nhìn. */
private const val CHANG_SIZE = 5

@Composable
fun LevelRoute(
    onBack: () -> Unit,
    onOpenLesson: (Int, Int) -> Unit,
    viewModel: LevelViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LevelScreen(
        state = state,
        onBack = onBack,
        onSelectTab = viewModel::selectTab,
        onOpenLesson = { onOpenLesson(state.level, it) },
        onRetry = viewModel::retry
    )
}

/**
 * Màn một cấp HSK (bản 1.4), dựng theo khung lộ trình của các app học ngôn ngữ thật (Duolingo: nút bài
 * lượn trái phải, có trạng thái xong / đang học / sắp tới, nhân vật đi cùng; Drops: mỗi nhóm có màu và hình riêng):
 *  - Đầu màn là "thẻ cấp": hình của cấp nhấp nhô, vòng tiến độ, một nút học tiếp duy nhất.
 *  - Bài từ vựng là các nút tròn có chữ Hán mở đầu bài, xếp thành đường lượn, 5 bài một chặng.
 *  - Bài đang học có quầng sáng và nhãn "Bạn ở đây", Bao đứng cạnh; mở màn là cuộn tới đó.
 * Một LazyColumn duy nhất (Bài 6): thẻ cấp, tab và nội dung cùng cuộn, không lồng danh sách.
 */
@Composable
fun LevelScreen(
    state: LevelUiState,
    onBack: () -> Unit,
    onSelectTab: (Int) -> Unit,
    onOpenLesson: (Int) -> Unit,
    onRetry: () -> Unit = {}
) {
    val listState = rememberLazyListState()
    val current = state.currentIndex
    // Mở màn thì cuộn tới bài đang học (nếu nó nằm dưới màn hình), như "nhảy tới vị trí của bạn".
    LaunchedEffect(state.isLoading, state.tab) {
        if (!state.isLoading && state.tab == 0 && current >= 3) {
            listState.animateScrollToItem(lessonItemIndex(current), scrollOffset = -360)
        }
    }
    Scaffold(
        topBar = { HanPathTopBar(levelName(state.level), onBack) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.padding(innerPadding).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val column = Modifier.widthIn(max = 640.dp).fillMaxWidth()
            item(key = "hero") { LevelHero(state, onOpenLesson, column) }
            item(key = "tabs") {
                SegmentedTabs(
                    options = listOf(
                        stringResource(R.string.level_bai_tu_vung, state.lessons.size),
                        stringResource(R.string.level_ngu_phap, state.grammar.size)
                    ),
                    selected = state.tab,
                    onSelect = onSelectTab,
                    modifier = column.padding(top = 16.dp, bottom = 8.dp)
                )
            }
            when {
                state.isLoading -> item(key = "loading") { LoadingBox(column.height(320.dp)) }
                state.loadError -> item(key = "error") { LoadErrorBox(onRetry = onRetry, onBack = onBack, modifier = column) }
                state.tab == 0 -> lessonPath(state, onOpenLesson, column)
                else -> grammarList(state.grammar, column)
            }
        }
    }
}

/** Vị trí của bài [lesson] trong LazyColumn: thẻ cấp + tab + một dòng tiêu đề trước mỗi chặng. */
private fun lessonItemIndex(lesson: Int): Int = 2 + lesson + (lesson / CHANG_SIZE + 1)

// ---------------------------------------------------------------- thẻ cấp

@Composable
private fun LevelHero(state: LevelUiState, onOpenLesson: (Int) -> Unit, modifier: Modifier) {
    val total = state.lessons.size
    val done = state.doneCount
    NeoCard(modifier, background = levelTint(state.level)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FloatingSticker(levelSticker(state.level), size = 76.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(levelNickname(state.level)), style = MaterialTheme.typography.headlineSmall)
                Text(
                    stringResource(R.string.level_tom_tat, state.lessons.sumOf { it.words.size }, total),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (total > 0) {
                ProgressRing(
                    progress = done / total.toFloat(),
                    label = stringResource(R.string.level_ring, done, total)
                )
            }
        }
        Curriculum.SELF_STUDY[state.level]?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (total > 0 && !state.isLoading) {
            Spacer(Modifier.height(14.dp))
            val next = state.currentIndex
            NeoButton(
                text = when {
                    next < 0 -> stringResource(R.string.level_on_lai)
                    done == 0 -> stringResource(R.string.level_bat_dau_bai, next + 1)
                    else -> stringResource(R.string.level_hoc_tiep_bai, next + 1)
                },
                onClick = { onOpenLesson(if (next < 0) 0 else next) },
                icon = R.drawable.ic_play,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// ---------------------------------------------------------------- lộ trình bài

private fun LazyListScope.lessonPath(state: LevelUiState, onOpenLesson: (Int) -> Unit, column: Modifier) {
    val chunks = state.lessons.chunked(CHANG_SIZE)
    chunks.forEachIndexed { c, chang ->
        item(key = "chang-$c") { ChangHeader(c, chang, column) }
        items(chang, key = { "lesson-${it.index}" }) { lesson ->
            val k = lesson.index % CHANG_SIZE
            val swing = SWING[k] * (if (c % 2 == 0) -1f else 1f)
            val changHasCurrent = chang.any { it.index == state.currentIndex }
            val mascot = when {
                lesson.index == state.currentIndex -> MascotPose.WAVE
                k == 2 && !changHasCurrent -> if (chang.all { it.score != null }) MascotPose.CHEER else MascotPose.READ
                else -> null
            }
            PathRow(
                lesson = lesson,
                swing = swing,
                isCurrent = lesson.index == state.currentIndex,
                mascot = mascot,
                onOpen = { onOpenLesson(lesson.index) },
                modifier = column
            )
        }
    }
}

/** Độ lệch ngang của 5 nút trong một chặng (tỉ lệ của biên độ): giữa → lệch dần → giữa, đổi phía mỗi chặng. */
private val SWING = floatArrayOf(0f, 0.55f, 1f, 0.55f, 0f)

@Composable
private fun ChangHeader(c: Int, chang: List<LessonItem>, modifier: Modifier) {
    val first = chang.first().index + 1
    val last = chang.last().index + 1
    val allDone = chang.all { it.score != null }
    Row(modifier.padding(top = 20.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(Modifier.weight(1f), thickness = 2.dp, color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.width(10.dp))
        if (allDone) {
            Sticker(R.drawable.st_trophy, size = 24.dp)
            Spacer(Modifier.width(4.dp))
        }
        Text(
            stringResource(R.string.level_chang, c + 1, first, last),
            style = MaterialTheme.typography.labelLarge,
            color = if (allDone) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(10.dp))
        HorizontalDivider(Modifier.weight(1f), thickness = 2.dp, color = MaterialTheme.colorScheme.outlineVariant)
    }
}

private val NODE = 72.dp

@Composable
private fun PathRow(
    lesson: LessonItem,
    swing: Float,
    isCurrent: Boolean,
    mascot: MascotPose?,
    onOpen: () -> Unit,
    modifier: Modifier
) {
    val entrance = rememberEntranceState()
    BoxWithConstraints(modifier) {
        // Biên độ ~20% bề ngang (đủ thấy là đường lượn, không đẩy nút ra mép), tối đa 88dp trên máy tính bảng.
        val amp: Dp = minOf(maxWidth * 0.2f, 88.dp)
        val x = amp * swing
        Box(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            if (mascot != null) {
                // Bao đứng ở phía trống của đường lượn.
                val onLeft = swing > 0f
                Mascot(
                    pose = mascot,
                    size = 76.dp,
                    idle = isCurrent,
                    modifier = Modifier
                        .align(if (onLeft) Alignment.CenterStart else Alignment.CenterEnd)
                        .padding(horizontal = 8.dp)
                )
            }
            Entrance(entrance, "node-${lesson.index}", lesson.index % CHANG_SIZE, Modifier.align(Alignment.TopCenter).offset(x = x)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (isCurrent) HereBubble()
                    LessonNode(lesson, isCurrent, onOpen)
                    Spacer(Modifier.height(if (lesson.score != null) 12.dp else 6.dp))
                    Text(stringResource(R.string.common_bai, lesson.index + 1), style = MaterialTheme.typography.titleSmall)
                    Text(
                        lesson.words.take(3).joinToString(" · ") { gloss(it) },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 150.dp)
                    )
                }
            }
        }
    }
}

/** Nghĩa ngắn nhất của một từ ("Bạn, anh / chị…" → "bạn") để xem nhanh bài này nói về gì. */
internal fun gloss(w: Word): String {
    val first = w.shortMeaning.split(',', ';', '/', '(', '.', ':').first().trim()
    // Nghĩa dài (thường là trợ từ: "trợ từ chỉ hành động…") chỉ giữ 3 tiếng đầu, để dòng xem nhanh không bị cắt dở.
    val short = first.split(' ').filter { it.isNotBlank() }.take(3).joinToString(" ")
    return short.replaceFirstChar { it.lowercase() }.ifBlank { w.hanzi }
}

/**
 * Nút bài: hình tròn nổi (bóng cứng), chữ Hán mở đầu bài ở giữa.
 * Xong = xanh ngọc + sao bên dưới; đang học = cam + quầng sáng lan ra; chưa học = nền giấy.
 * Nhấn thì nút lún xuống bằng độ dày bóng (giống mọi thứ bấm được khác trong app).
 */
@Composable
private fun LessonNode(lesson: LessonItem, isCurrent: Boolean, onOpen: () -> Unit) {
    val colors = HanPathTheme.colors
    val done = lesson.score != null
    val bg = when {
        isCurrent -> MaterialTheme.colorScheme.primary
        done -> colors.ok
        else -> MaterialTheme.colorScheme.surface
    }
    val fg = when {
        isCurrent -> MaterialTheme.colorScheme.onPrimary
        done -> colors.ink
        else -> MaterialTheme.colorScheme.onSurface
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val depth by animateFloatAsState(if (pressed) 1f else 0f, HanPathMotion.press(), label = "node-press")
    val shadow = 5.dp
    val still = LocalInspectionMode.current || rememberReduceMotion()
    val pulse = if (isCurrent && !still) {
        rememberInfiniteTransition(label = "here").animateFloat(
            0f, 1f, infiniteRepeatable(tween(1600, easing = HanPathMotion.EaseOut), RepeatMode.Restart), label = "pulse"
        ).value
    } else -1f
    val halo = MaterialTheme.colorScheme.primary
    val label = when {
        isCurrent -> stringResource(R.string.level_node_current, lesson.index + 1)
        done -> stringResource(R.string.level_node_done, lesson.index + 1, ((lesson.score ?: 0.0) * 100).toInt())
        else -> stringResource(R.string.level_node_new, lesson.index + 1)
    }
    val action = stringResource(R.string.level_hoc_bai, lesson.index + 1)
    Box(contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(NODE + shadow)
                .drawBehind {
                    if (pulse >= 0f) {
                        val r = size.minDimension / 2
                        drawCircle(halo.copy(alpha = 0.35f * (1f - pulse)), radius = r * (0.9f + 0.45f * pulse))
                    }
                }
                .clearAndSetSemantics {
                    contentDescription = label
                    role = Role.Button
                    onClick(action) { onOpen(); true }
                },
            contentAlignment = Alignment.TopStart
        ) {
            Box(
                Modifier
                    .size(NODE)
                    .graphicsLayer { translationY = shadow.toPx() * depth }
                    .neoBox(bg, colors.line, shadow * (1f - depth), border = 2.5.dp, shape = CircleShape)
                    .clickable(interactionSource = interaction, indication = null, onClick = onOpen),
                contentAlignment = Alignment.Center
            ) {
                // Cả từ mở đầu bài, không cắt chữ: từ dài thì chữ nhỏ lại cho vừa nút.
                val lead = lesson.words.firstOrNull()?.hanzi.orEmpty()
                val size = when (lead.length) { 0, 1, 2 -> HanziStyle.medium.fontSize; 3 -> 20.sp; else -> 15.sp }
                Text(lead, style = HanziStyle.medium.copy(fontSize = size, lineHeight = size * 1.2f), color = fg, maxLines = 1)
            }
        }
        if (done) {
            StarRow(starsFor(((lesson.score ?: 0.0) * 100).roundToInt(), 100), size = 20.dp, modifier = Modifier.align(Alignment.BottomCenter).offset(y = 10.dp))
        }
    }
}

/** Nhãn "Bạn ở đây" phía trên nút đang học, nhún nhẹ để mắt tìm ra ngay khi cuộn. */
@Composable
private fun HereBubble() {
    val still = LocalInspectionMode.current || rememberReduceMotion()
    val bob = if (still) 0f else rememberInfiniteTransition(label = "bubble").animateFloat(
        0f, 1f, infiniteRepeatable(tween(900, easing = HanPathMotion.EaseOut), RepeatMode.Reverse), label = "bob"
    ).value
    val colors = HanPathTheme.colors
    val surface = MaterialTheme.colorScheme.surface
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(bottom = 6.dp).graphicsLayer { translationY = -4.dp.toPx() * bob }
    ) {
        Box(Modifier.neoBox(surface, colors.line, 0.dp, shape = CircleShape).padding(horizontal = 12.dp, vertical = 5.dp)) {
            Text(stringResource(R.string.level_ban_o_day), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        Canvas(Modifier.size(width = 14.dp, height = 8.dp).offset(y = (-2).dp)) {
            val p = Path().apply { moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width / 2, size.height); close() }
            drawPath(p, surface)
            drawLine(colors.line, androidx.compose.ui.geometry.Offset(0f, 0f), androidx.compose.ui.geometry.Offset(size.width / 2, size.height), 2.dp.toPx())
            drawLine(colors.line, androidx.compose.ui.geometry.Offset(size.width, 0f), androidx.compose.ui.geometry.Offset(size.width / 2, size.height), 2.dp.toPx())
        }
    }
}

// ---------------------------------------------------------------- ngữ pháp

/** Ngữ pháp gom theo nhóm; bấm vào nhóm để mở ra (animateContentSize, Bài 6). */
private fun LazyListScope.grammarList(points: List<GrammarPoint>, column: Modifier) {
    val groups = points.groupBy { it.category }.entries.toList()
    items(groups, key = { "g-${it.key}" }) { (category, list) ->
        var open by rememberSaveable(category) { mutableStateOf(false) }
        NeoCard(
            onClick = { open = !open },
            onClickLabel = if (open) stringResource(R.string.level_thu_gon) else stringResource(R.string.level_mo_nhom, category),
            modifier = column.padding(vertical = 6.dp).animateContentSize(),
            background = if (open) HanPathTheme.colors.highlightSoft else MaterialTheme.colorScheme.surface
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(category, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Tag("${list.size}")
            }
            if (open) {
                list.forEach { g ->
                    Spacer(Modifier.height(10.dp))
                    if (g.detail.isNotBlank()) Text(g.detail, style = MaterialTheme.typography.labelLarge)
                    Text(g.content, style = MaterialTheme.typography.bodyLarge)
                    if (g.contentVi.isNotBlank()) {
                        Text(g.contentVi, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@HanPathPreviews
@Composable
internal fun LevelPreview() {
    PreviewSurface {
        LevelScreen(
            state = LevelUiState(
                level = 1, isLoading = false,
                lessons = (0 until 8).map { i ->
                    LessonItem(i, if (i % 2 == 0) PreviewData.words else PreviewData.words.reversed(), score = listOf(1.0, 0.85, 0.7).getOrNull(i))
                }
            ),
            onBack = {}, onSelectTab = {}, onOpenLesson = {}
        )
    }
}

@HanPathPreviews
@Composable
internal fun LevelAdvancedPreview() {
    PreviewSurface {
        LevelScreen(
            state = LevelUiState(
                level = 5, isLoading = false,
                lessons = (0 until 6).map { i -> LessonItem(i, PreviewData.words, score = null) }
            ),
            onBack = {}, onSelectTab = {}, onOpenLesson = {}
        )
    }
}
