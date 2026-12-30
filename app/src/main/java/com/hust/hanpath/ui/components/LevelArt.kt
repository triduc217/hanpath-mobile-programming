package com.hust.hanpath.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hust.hanpath.R
import com.hust.hanpath.ui.theme.HanPathMotion
import com.hust.hanpath.ui.theme.HanPathTheme
import com.hust.hanpath.ui.theme.rememberReduceMotion

/*
 * Nhận diện từng cấp HSK (bản 1.4). Mỗi cấp là một chặng của hành trình, có hình riêng và nền riêng,
 * để HSK 1 không còn trông y hệt HSK 6: mầm non → đốt tre → cánh diều → ra khơi → bảo tháp → đỉnh núi → vương miện.
 * Hình vẽ bằng docs/design/stickers/stickers.py (cùng nét với Bao), không dùng emoji bàn phím.
 */

@DrawableRes
fun levelSticker(level: Int): Int = when (level) {
    1 -> R.drawable.st_lv1_sprout
    2 -> R.drawable.st_lv2_bamboo
    3 -> R.drawable.st_lv3_kite
    4 -> R.drawable.st_lv4_sailboat
    5 -> R.drawable.st_lv5_pagoda
    6 -> R.drawable.st_lv6_mountain
    else -> R.drawable.st_lv7_crown
}

@StringRes
fun levelNickname(level: Int): Int = when (level) {
    1 -> R.string.level_nick_1
    2 -> R.string.level_nick_2
    3 -> R.string.level_nick_3
    4 -> R.string.level_nick_4
    5 -> R.string.level_nick_5
    6 -> R.string.level_nick_6
    else -> R.string.level_nick_7
}

/**
 * Nền nhạt của cấp (bản 1.6): lần lượt tím, xanh ngọc, đào, san hô, lime của bảng pastel. Chỉ là nền rất nhạt,
 * chữ trên đó vẫn màu mực, nên các cấp phân biệt được mà màn không bị rối như bản 1.4.
 */
@Composable
fun levelTint(level: Int): Color = HanPathTheme.colors.pastelSoft[(level - 1).coerceAtLeast(0) % 5]

/** Huy hiệu cấp: hình của cấp trong vòng tròn nền xám nhạt, có viền. Dùng đầu dòng (danh sách cấp, tiến độ). */
@Composable
fun LevelBadge(level: Int, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(levelTint(level))
            .border(2.dp, HanPathTheme.colors.line, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Sticker(levelSticker(level), size = size * 0.78f)
    }
}

/**
 * Hình nhấp nhô nhẹ tại chỗ (lên xuống 3dp, chu kỳ 2,4 giây), cho hình chính của màn có sức sống.
 * Đứng yên khi máy tắt hiệu ứng và trong @Preview.
 */
@Composable
fun FloatingSticker(@DrawableRes res: Int, size: Dp, modifier: Modifier = Modifier, description: String? = null) {
    val still = LocalInspectionMode.current || rememberReduceMotion()
    val shift = if (still) 0f else {
        val t = rememberInfiniteTransition(label = "float")
        t.animateFloat(-1f, 1f, infiniteRepeatable(tween(1200, easing = HanPathMotion.EaseOut), RepeatMode.Reverse), label = "y").value
    }
    Sticker(res, size = size, description = description, modifier = modifier.graphicsLayer { translationY = shift * 3.dp.toPx() })
}

/**
 * Vòng tiến độ: nền kem, cung cam chạy từ 0 tới [progress] lần đầu hiện ra (450 ms, giảm tốc),
 * chữ phần trăm ở giữa. Màu cam theo quy tắc: thanh tiến độ luôn cam.
 */
@Composable
fun ProgressRing(progress: Float, label: String, modifier: Modifier = Modifier, size: Dp = 64.dp) {
    val still = LocalInspectionMode.current || rememberReduceMotion()
    val sweep = remember { Animatable(if (still) progress else 0f) }
    LaunchedEffect(progress) { sweep.animateTo(progress.coerceIn(0f, 1f), HanPathMotion.state(HanPathMotion.SLOW)) }
    val track = MaterialTheme.colorScheme.surfaceVariant
    val fill = MaterialTheme.colorScheme.primary
    val line = HanPathTheme.colors.line
    Box(modifier.size(size).clearAndSetSemantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val w = 8.dp.toPx()
            val inset = w / 2 + 1.dp.toPx()
            val arc = Size(this.size.width - inset * 2, this.size.height - inset * 2)
            val tl = Offset(inset, inset)
            drawCircle(line, radius = this.size.minDimension / 2 - inset + w / 2 + 1.dp.toPx(), style = Stroke(2.dp.toPx()))
            drawArc(track, 0f, 360f, false, tl, arc, style = Stroke(w))
            if (sweep.value > 0f) drawArc(fill, -90f, 360f * sweep.value, false, tl, arc, style = Stroke(w, cap = StrokeCap.Round))
        }
        Text("${(progress * 100).toInt()}%", style = if (size < 56.dp) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLarge)
    }
}

/** Ba ngôi sao hình dán (vàng = đạt, kem = chưa), đọc thành một câu cho TalkBack. */
@Composable
fun StarRow(stars: Int, modifier: Modifier = Modifier, size: Dp = 18.dp, description: String? = null) {
    val label = description ?: stringResource(R.string.level_x_sao, stars)
    Row(modifier.clearAndSetSemantics { contentDescription = label }) {
        repeat(3) { i ->
            Sticker(if (i < stars) R.drawable.st_star_on else R.drawable.st_star_off, size = size)
        }
    }
}

/**
 * Hình dán đặt trên nền tròn pastel (bản 1.6): dùng ở tiêu đề mục, số liệu, dòng cài đặt.
 * Màu nền lấy theo ý nghĩa của hình ([stickerTintIndex]) nên cùng hình luôn cùng màu.
 */
@Composable
fun StickerBadge(@DrawableRes res: Int, modifier: Modifier = Modifier, size: Dp = 40.dp, tint: Color? = null) {
    Box(
        modifier.size(size).clip(CircleShape).background(tint ?: HanPathTheme.colors.pastelSoft[stickerTintIndex(res)]),
        contentAlignment = Alignment.Center
    ) {
        Sticker(res, size = size * 0.8f)
    }
}
