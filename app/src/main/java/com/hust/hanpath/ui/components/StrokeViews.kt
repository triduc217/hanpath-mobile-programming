package com.hust.hanpath.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.ui.draw.clip
import com.hust.hanpath.ui.theme.HanPathShapes
import androidx.compose.foundation.layout.height
import androidx.compose.ui.platform.LocalInspectionMode
import com.hust.hanpath.R
import androidx.compose.ui.res.stringResource
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hust.hanpath.domain.stroke.CharStrokes
import com.hust.hanpath.domain.stroke.PathCommand
import com.hust.hanpath.domain.stroke.SvgPathParser
import com.hust.hanpath.ui.AppViewModelProvider
import com.hust.hanpath.ui.theme.HanPathTheme
import kotlinx.coroutines.delay

/** Đổi danh sách lệnh path (toạ độ 1024) thành Path của Compose. */
fun List<PathCommand>.toComposePath(): Path = Path().apply {
    for (c in this@toComposePath) when (c) {
        is PathCommand.MoveTo -> moveTo(c.x, c.y)
        is PathCommand.LineTo -> lineTo(c.x, c.y)
        is PathCommand.QuadTo -> quadraticTo(c.x1, c.y1, c.x, c.y)
        is PathCommand.CubicTo -> cubicTo(c.x1, c.y1, c.x2, c.y2, c.x, c.y)
        PathCommand.Close -> close()
    }
}

/** Kẻ ô chữ điền (米字格) làm nền tập viết. */
private fun DrawScope.drawGuideGrid(color: Color) {
    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
    val w = size.width
    val h = size.height
    val stroke = 1.dp.toPx()
    drawLine(color, Offset(w / 2, 0f), Offset(w / 2, h), stroke, pathEffect = dash)
    drawLine(color, Offset(0f, h / 2), Offset(w, h / 2), stroke, pathEffect = dash)
    drawLine(color, Offset(0f, 0f), Offset(w, h), stroke, pathEffect = dash)
    drawLine(color, Offset(w, 0f), Offset(0f, h), stroke, pathEffect = dash)
}

/**
 * Hoạt ảnh thứ tự nét: các nét lần lượt hiện ra (Animatable + LaunchedEffect, Bài 6 và Bài 8).
 * [replayKey] đổi giá trị thì chạy lại từ đầu.
 */
@Composable
fun StrokeOrderCanvas(
    strokes: CharStrokes,
    modifier: Modifier = Modifier,
    replayKey: Int = 0
) {
    val paths = remember(strokes) { strokes.strokes.map { it.toComposePath() } }
    var shown by remember(strokes, replayKey) { mutableIntStateOf(0) }
    val alpha = remember(strokes, replayKey) { Animatable(0f) }
    val ink = MaterialTheme.colorScheme.onSurface
    val ghost = MaterialTheme.colorScheme.outlineVariant
    val accent = MaterialTheme.colorScheme.primary

    LaunchedEffect(strokes, replayKey) {
        shown = 0
        for (i in paths.indices) {
            shown = i
            alpha.snapTo(0f)
            alpha.animateTo(1f, tween(durationMillis = 450))
            delay(120)
        }
        shown = paths.size
    }

    val description = stringResource(R.string.stroke_thu_tu_net_chu, strokes.char, strokes.strokeCount)
    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            .clip(HanPathShapes.card)
            .background(MaterialTheme.colorScheme.surface)
            .border(2.dp, HanPathTheme.colors.line, HanPathShapes.card)
            .semantics { contentDescription = description }
    ) {
        drawGuideGrid(ghost)
        val factor = size.minDimension / SvgPathParser.BOX
        withTransform({ scale(factor, factor, pivot = Offset.Zero) }) {
            paths.forEach { drawPath(it, ghost) }
            for (i in 0 until minOf(shown, paths.size)) drawPath(paths[i], ink)
            if (shown < paths.size) drawPath(paths[shown], accent.copy(alpha = alpha.value))
        }
    }
}

/**
 * Khung xem thứ tự nét của cả một từ (nhiều chữ), dữ liệu tải qua [StrokeViewModel].
 * Trong @Preview không có Application để tạo ViewModel nên chỉ vẽ khung giữ chỗ.
 */
@Composable
fun StrokeOrderPanel(text: String, modifier: Modifier = Modifier) {
    if (LocalInspectionMode.current) {
        Box(
            modifier.fillMaxWidth().height(120.dp).border(2.dp, HanPathTheme.colors.line, HanPathShapes.card),
            contentAlignment = Alignment.Center
        ) { Text(text, style = MaterialTheme.typography.headlineMedium) }
        return
    }
    StrokeOrderPanelContent(text, modifier)
}

@Composable
private fun StrokeOrderPanelContent(
    text: String,
    modifier: Modifier = Modifier,
    viewModel: StrokeViewModel = viewModel(key = "strokes:$text", factory = AppViewModelProvider.Factory)
) {
    LaunchedEffect(text) { viewModel.load(text) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var replay by remember { mutableIntStateOf(0) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (val s = state) {
            StrokeUiState.Loading -> LoadingBox(Modifier.widthIn(max = 260.dp), stringResource(R.string.stroke_dang_tai_thu_tu_net))
            is StrokeUiState.Error -> MessageBox(
                title = stringResource(R.string.stroke_chua_tai_duoc_thu_tu),
                body = s.message.asString(),
                actionLabel = stringResource(R.string.common_thu_lai),
                onAction = { viewModel.load(text, force = true) }
            )
            is StrokeUiState.Success -> {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(s.chars, key = { it.char }) { ch ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            StrokeOrderCanvas(ch, Modifier.size(if (s.chars.size == 1) 200.dp else 150.dp), replay)
                            Text(stringResource(R.string.stroke_net, ch.strokeCount), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                TextButton(onClick = { replay++ }) { Text(stringResource(R.string.stroke_xem_lai_thu_tu_net)) }
            }
        }
    }
}

/**
 * Bảng tập viết: kéo ngón tay để viết (pointerInput + detectDragGestures).
 * [hint] hiện mờ chữ mẫu phía sau. Trạng thái nét vẽ chỉ là trạng thái giao diện nên giữ bằng remember.
 */
@Composable
fun DrawingPad(
    modifier: Modifier = Modifier,
    hint: String? = null,
    resetKey: Any? = null
) {
    val strokes = remember(resetKey) { mutableStateListOf<List<Offset>>() }
    var current by remember(resetKey) { mutableStateOf<List<Offset>>(emptyList()) }
    val ink = MaterialTheme.colorScheme.onSurface
    val ghost = MaterialTheme.colorScheme.outlineVariant
    var showHint by remember(resetKey) { mutableStateOf(false) }

    val padDescription = stringResource(R.string.stroke_o_tap_viet_chu_han)
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(HanPathShapes.card)
                .background(MaterialTheme.colorScheme.surface)
                .border(2.dp, HanPathTheme.colors.line, HanPathShapes.card)
                .semantics { contentDescription = padDescription },
            contentAlignment = Alignment.Center
        ) {
            if (showHint && hint != null) {
                Text(
                    hint,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = MaterialTheme.typography.displayLarge.fontSize * 2
                    ),
                    color = ghost,
                    textAlign = TextAlign.Center
                )
            }
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(resetKey) {
                        detectDragGestures(
                            onDragStart = { start -> current = listOf(start) },
                            onDrag = { change, _ ->
                                change.consume()
                                current = current + change.position
                            },
                            onDragEnd = {
                                if (current.size > 1) strokes.add(current)
                                current = emptyList()
                            },
                            onDragCancel = { current = emptyList() }
                        )
                    }
            ) {
                drawGuideGrid(ghost)
                val style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                (strokes + listOf(current)).forEach { pts ->
                    if (pts.size > 1) {
                        val path = Path().apply {
                            moveTo(pts.first().x, pts.first().y)
                            pts.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(path, ink, style = style)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
            TextButton(onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) }) { Text(stringResource(R.string.stroke_xoa_net_cuoi)) }
            TextButton(onClick = { strokes.clear() }) { Text(stringResource(R.string.stroke_viet_lai)) }
            if (hint != null) {
                TextButton(onClick = { showHint = !showHint }) { Text(if (showHint) stringResource(R.string.stroke_an_chu_mau) else stringResource(R.string.stroke_hien_chu_mau)) }
            }
        }
    }
}
