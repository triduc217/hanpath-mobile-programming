package com.hust.hanpath.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.luminance
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hust.hanpath.R
import com.hust.hanpath.ui.preview.HanPathPreviews
import com.hust.hanpath.ui.preview.PreviewSurface
import com.hust.hanpath.ui.theme.HanPathMotion
import com.hust.hanpath.ui.theme.HanPathShapes
import com.hust.hanpath.ui.theme.HanPathTheme
import com.hust.hanpath.ui.theme.rememberReduceMotion

/**
 * Năm tư thế của linh vật Bao (gấu trúc 包). Ảnh là vector drawable (Bài 6) sinh từ SVG
 * bằng docs/design/mascot/bao.py; mỗi tư thế gắn với một khoảnh khắc cố định:
 *  - WAVE: chào ở màn Hôm nay · CHEER: làm bài đạt · OOPS: chưa đạt / lỗi / không tìm thấy
 *  - SLEEP: không còn thẻ nào đến hạn · READ: đang tải, danh sách trống chờ nội dung
 */
enum class MascotPose(@param:DrawableRes val drawable: Int, @param:StringRes val description: Int) {
    WAVE(R.drawable.bao_wave, R.string.mascot_wave),
    CHEER(R.drawable.bao_cheer, R.string.mascot_cheer),
    OOPS(R.drawable.bao_oops, R.string.mascot_oops),
    SLEEP(R.drawable.bao_sleep, R.string.mascot_sleep),
    READ(R.drawable.bao_read, R.string.mascot_read)
}

/**
 * Vẽ Bao trên nền tròn (để mảng đen của gấu trúc vẫn nổi trong giao diện tối).
 * [idle]: nhún nhẹ liên tục (chỉ dùng ở chỗ Bao là nhân vật chính của màn hình).
 * [entrance]: hiện ra bằng lò xo khi vừa vào màn hình.
 * Cả hai tắt khi người dùng giảm chuyển động hoặc trong @Preview.
 */
@Composable
fun Mascot(
    pose: MascotPose,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    idle: Boolean = false,
    entrance: Boolean = false,
    backdrop: Color? = HanPathTheme.colors.mascotBackdrop
) {
    val still = LocalInspectionMode.current || rememberReduceMotion()
    val bob = if (idle && !still) {
        val transition = rememberInfiniteTransition(label = "bao-idle")
        transition.animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse),
            label = "bob"
        ).value
    } else 0f
    val appear = remember(pose) { Animatable(if (entrance && !still) 0f else 1f) }
    LaunchedEffect(pose) { if (appear.value < 1f) appear.animateTo(1f, HanPathMotion.celebrate()) }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                val e = 0.8f + 0.2f * appear.value
                scaleX = e; scaleY = e
                alpha = appear.value
            },
        contentAlignment = Alignment.Center
    ) {
        if (backdrop != null) {
            Box(
                Modifier
                    .size(size * 0.86f)
                    .align(Alignment.BottomCenter)
                    .clip(CircleShape)
                    .background(backdrop)
            )
        }
        Image(
            painter = painterResource(pose.drawable),
            contentDescription = stringResource(pose.description),
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    translationY = -bob * size.toPx() * 0.035f
                    // Nhún: hơi dẹt ở đáy, hơi dài ở đỉnh, quanh điểm chạm đất.
                    scaleY = 1f + bob * 0.025f
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.95f)
                }
        )
    }
}

/** Bao nói một câu: bong bóng thoại có đuôi chỉ về phía Bao. */
@Composable
fun MascotBubble(
    pose: MascotPose,
    text: String,
    modifier: Modifier = Modifier,
    mascotSize: Dp = 88.dp,
    idle: Boolean = false,
    bubbleColor: Color = MaterialTheme.colorScheme.surface,
    content: (@Composable () -> Unit)? = null
) {
    val line = HanPathTheme.colors.line
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Mascot(pose, size = mascotSize, idle = idle)
        Column(
            Modifier
                .weight(1f)
                .drawBehind {
                    // Đuôi bong bóng: tam giác nhỏ bên trái, cùng màu nền và viền.
                    val h = size.height
                    val tail = Path().apply {
                        moveTo(2f, h * 0.42f); lineTo(-10.dp.toPx(), h * 0.55f); lineTo(2f, h * 0.66f); close()
                    }
                    drawPath(tail, bubbleColor)
                    drawPath(tail, line, style = Stroke(2.dp.toPx()))
                }
                .neoBox(bubbleColor, line, shadow = 0.dp, shape = HanPathShapes.card)
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Text(text, style = MaterialTheme.typography.titleMedium, color = if (bubbleColor == MaterialTheme.colorScheme.surface) MaterialTheme.colorScheme.onSurface else HanPathTheme.colors.ink)
            content?.invoke()
        }
    }
}

/** Số sao theo điểm: dưới 50% là 0 sao, từ 50% là 1, từ 80% (mức đạt) là 2, tuyệt đối là 3. */
fun starsFor(correct: Int, total: Int): Int {
    if (total <= 0) return 0
    val r = correct.toDouble() / total
    return when {
        r >= 1.0 -> 3
        r >= 0.8 -> 2
        r >= 0.5 -> 1
        else -> 0
    }
}

/** Câu khen theo số sao: 3 sao "Tuyệt vời", 2 sao "Làm tốt lắm", dưới đó "Thêm chút nữa". */
@Composable
fun resultTitle(stars: Int): String = stringResource(
    when {
        stars >= 3 -> R.string.result_great
        stars == 2 -> R.string.result_good
        else -> R.string.result_try_again
    }
)

/**
 * Phần đầu màn kết quả, dùng chung cho bài từ vựng, bài kiểm tra, luyện đề và phiên ôn:
 * Bao reo mừng (đạt) hoặc bối rối (chưa đạt), 3 ngôi sao bật ra lần lượt, tiêu đề và lời nhắn.
 */
@Composable
fun ResultHero(
    passed: Boolean,
    stars: Int,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val colors = HanPathTheme.colors
    val still = LocalInspectionMode.current || rememberReduceMotion()
    val starScales = remember { List(3) { Animatable(if (still) 1f else 0f) } }
    LaunchedEffect(stars) {
        if (still) return@LaunchedEffect
        starScales.forEachIndexed { i, a ->
            kotlinx.coroutines.delay(if (i == 0) 250L else 140L)
            a.animateTo(1f, HanPathMotion.celebrate())
        }
    }
    val starLabel = stringResource(R.string.result_stars, stars)
    // Nền nhạt (không dùng vàng đậm) để sao vàng nổi lên; chữ đổi màu theo độ sáng của nền.
    val bg = if (passed) colors.highlightSoft else colors.accentSoft
    val fg = if (bg.luminance() > 0.4f) colors.ink else MaterialTheme.colorScheme.onSurface
    NeoCard(modifier = modifier, background = bg) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Nền sau Bao: nền thẻ sáng thì trắng mờ, nền thẻ tối thì vàng nhạt để mảng đen của gấu trúc không chìm.
            val plate = if (bg.luminance() > 0.4f) Color.White.copy(alpha = 0.55f) else colors.mascotBackdrop
            Mascot(if (passed) MascotPose.CHEER else MascotPose.OOPS, size = 140.dp, entrance = true, backdrop = plate)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.semantics { contentDescription = starLabel }
            ) {
                starScales.forEachIndexed { i, a ->
                    // Sao hình dán (cùng nét với Bao), sao giữa to hơn; bật ra lần lượt bằng lò xo nảy.
                    Sticker(
                        if (i < stars) R.drawable.st_star_on else R.drawable.st_star_off,
                        size = if (i == 1) 52.dp else 42.dp,
                        modifier = Modifier.graphicsLayer {
                            scaleX = a.value; scaleY = a.value
                            rotationZ = (1f - a.value) * (if (i == 0) -30f else 30f)
                        }
                    )
                }
            }
            Text(title, style = MaterialTheme.typography.headlineMedium, color = fg, textAlign = TextAlign.Center)
            Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = fg, textAlign = TextAlign.Center)
        }
    }
}

@HanPathPreviews
@Composable
internal fun MascotPreview() {
    PreviewSurface {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            MascotBubble(MascotPose.WAVE, stringResource(R.string.greeting_evening))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MascotPose.entries.forEach { Mascot(it, size = 60.dp) }
            }
            ResultHero(passed = true, stars = 2, title = stringResource(R.string.result_great), subtitle = "18/20")
        }
    }
}
