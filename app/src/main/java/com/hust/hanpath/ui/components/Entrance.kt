package com.hust.hanpath.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import com.hust.hanpath.ui.theme.HanPathMotion
import com.hust.hanpath.ui.theme.rememberReduceMotion
import kotlinx.coroutines.delay

/** Nhớ những khối đã hiện ra trên một màn hình, để cuộn đi rồi cuộn lại không chạy hiệu ứng lần nữa. */
class EntranceState internal constructor() {
    internal val played = mutableSetOf<Any>()
}

@Composable
fun rememberEntranceState(): EntranceState = remember { EntranceState() }

/**
 * Hiện khối [content] bằng cách mờ dần và trồi lên 16dp, trễ theo thứ tự [index] (tối đa 6 bậc × 45 ms),
 * chỉ ở lần đầu khối xuất hiện trên màn hình. Mục đích: cho mắt đọc từ trên xuống khi mở màn,
 * không phải để trang trí. Tắt trong @Preview và khi người dùng giảm chuyển động.
 */
@Composable
fun Entrance(state: EntranceState, key: Any, index: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val still = LocalInspectionMode.current || rememberReduceMotion()
    val progress = remember(key) { Animatable(if (!still && state.played.add(key)) 0f else 1f) }
    LaunchedEffect(key) {
        if (progress.value < 1f) {
            delay(minOf(index, 6) * 45L)
            progress.animateTo(1f, HanPathMotion.state(HanPathMotion.SLOW))
        }
    }
    Box(
        modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * 16.dp.toPx()
        }
    ) { content() }
}

/**
 * Chuyển nội dung theo trục ngang (shared axis X của Material): nội dung mới trượt vào một đoạn ngắn
 * từ phía đang đi tới và hiện dần, nội dung cũ trượt ra phía ngược lại. Ra nhanh hơn vào.
 */
fun AnimatedContentTransitionScope<Int>.slideAcross(forward: Boolean): ContentTransform {
    val sign = if (forward) 1 else -1
    val enter = slideInHorizontally(HanPathMotion.slide()) { w -> sign * w / 5 } + fadeIn(HanPathMotion.state())
    val exit = slideOutHorizontally(HanPathMotion.slide()) { w -> -sign * w / 5 } + fadeOut(HanPathMotion.state(HanPathMotion.FAST))
    return enter togetherWith exit
}
