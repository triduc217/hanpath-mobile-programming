package com.hust.hanpath.ui.components

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.hust.hanpath.R
import com.hust.hanpath.ui.today.DayBar
import com.hust.hanpath.ui.theme.HanPathMotion
import com.hust.hanpath.ui.theme.HanPathShapes
import com.hust.hanpath.ui.theme.HanPathTheme
import com.hust.hanpath.ui.theme.rememberReduceMotion
import kotlinx.coroutines.delay

/**
 * Biểu đồ cột 7 ngày: các cột mọc lên lần lượt từ đáy (giải thích: số liệu vừa được tính),
 * cột hôm nay màu cam, các ngày khác màu vàng thương hiệu (xanh ngọc chỉ dành cho đúng/sai). Gộp thành một mô tả cho trình đọc màn hình.
 */
@Composable
fun WeekChart(week: List<DayBar>, modifier: Modifier = Modifier, onEmptyAction: (() -> Unit)? = null) {
    val max = (week.maxOfOrNull { it.count } ?: 0).coerceAtLeast(1)
    val dayNames = week.map { weekdayName(it.day) }
    val summary = week.indices.joinToString { "${dayNames[it]}: ${week[it].count}" }
    val chartDescription = stringResource(R.string.today_bieu_do_luot_on_7, summary)
    val still = LocalInspectionMode.current || rememberReduceMotion()
    val grow = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(week.size) { if (grow.value < 1f) { delay(150); grow.animateTo(1f, HanPathMotion.state(HanPathMotion.SLOW * 2)) } }
    val colors = HanPathTheme.colors
    NeoCard(modifier = modifier.fillMaxWidth()) {
        Text(stringResource(R.string.today_luot_on_7_ngay_qua), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(12.dp))
        // Cả tuần chưa có lượt nào: bảy cột số 0 không nói được gì, thay bằng một câu và việc nên làm (review 1.7).
        if (week.all { it.count == 0 }) {
            EmptyWeek(onEmptyAction)
            return@NeoCard
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .clearAndSetSemantics { contentDescription = chartDescription },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            week.forEachIndexed { i, day ->
                val fraction = day.count / max.toFloat()
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text("${day.count}", style = MaterialTheme.typography.labelSmall)
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(fraction.coerceAtLeast(0.04f) * 0.72f)
                            .graphicsLayer {
                                // Mọc từ đáy lên, cột sau trễ hơn cột trước một chút.
                                val t = ((grow.value * 1.3f) - i * 0.05f).coerceIn(0f, 1f)
                                scaleY = t
                                transformOrigin = TransformOrigin(0.5f, 1f)
                            }
                            .clip(HanPathShapes.control)
                            .background(if (day.isToday) MaterialTheme.colorScheme.primary else colors.chartBar)
                            .border(1.5.dp, colors.line, HanPathShapes.control)
                    )
                    Spacer(Modifier.height(4.dp))
                    // Hôm nay: chữ đậm màu tím, không chỉ dựa vào màu cột (audit 1.6, chế độ tối).
                    Text(
                        dayNames[i],
                        style = if (day.isToday) MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold) else MaterialTheme.typography.labelSmall,
                        color = if (day.isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyWeek(onAction: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth().heightIn(min = 132.dp), verticalAlignment = Alignment.CenterVertically) {
        StickerBadge(R.drawable.st_reviewed, size = 56.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.chart_trong_tieu_de), style = MaterialTheme.typography.titleSmall)
            Text(
                stringResource(R.string.chart_trong_noi_dung),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (onAction != null) {
                Spacer(Modifier.height(4.dp))
                NeoButton(stringResource(R.string.chart_vao_hoc), onAction, kind = NeoButtonKind.SECONDARY)
            }
        }
    }
}
