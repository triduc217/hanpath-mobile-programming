package com.hust.hanpath.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset

/**
 * Bộ chuyển động duy nhất của app (Bài 6: animation). Mỗi hiệu ứng phải trả lời được "để làm gì":
 * phản hồi khi nhấn, báo đổi trạng thái, nối mạch khi chuyển màn, hoặc khen ở khoảnh khắc hiếm (học xong bài).
 *  - Nhấn: lò xo cứng, gần như tức thì.
 *  - Đổi trạng thái: 120–240 ms, giảm tốc mạnh (không bao giờ ease-in khi xuất hiện).
 *  - Chuyển màn: 300 ms; tab ngang hàng chỉ mờ dần, không trượt.
 *  - Ăn mừng: lò xo nảy nhẹ, chỉ ở màn kết quả.
 */
object HanPathMotion {
    /** Giảm tốc mạnh, dùng cho mọi thứ xuất hiện (tương đương cubic-bezier(0.23, 1, 0.32, 1)). */
    val EaseOut = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

    const val FAST = 120
    const val MEDIUM = 240
    const val SCREEN = 300
    const val SLOW = 450

    fun <T> press() = spring<T>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
    fun <T> settle() = spring<T>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
    fun <T> celebrate() = spring<T>(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
    fun <T> state(duration: Int = MEDIUM) = tween<T>(durationMillis = duration, easing = EaseOut)
    fun slide() = tween<IntOffset>(durationMillis = SCREEN, easing = EaseOut)
}

/**
 * Người dùng có tắt hiệu ứng trong Cài đặt nhà phát triển / Hỗ trợ tiếp cận không
 * (thang thời lượng animation = 0). Khi tắt, app bỏ chuyển động lặp lại (Bao nhún) và rung lắc.
 */
@Composable
fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}
