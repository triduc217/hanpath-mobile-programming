package com.hust.hanpath.ui.components

import com.hust.hanpath.ui.preview.HanPathPreviews
import com.hust.hanpath.ui.preview.PreviewSurface
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hust.hanpath.R
import com.hust.hanpath.ui.theme.HanPathShapes
import com.hust.hanpath.ui.theme.rememberReduceMotion
import kotlin.coroutines.cancellation.CancellationException

/**
 * Trạng thái chung của một trang (review 1.7): lỗi tải có lối ra, hỏi trước khi bỏ dở,
 * khung chờ giữ đúng bố cục để số liệu không nhảy khi dữ liệu về.
 */

/** Chạy một lần tải; lỗi thật thì trả về failure, còn huỷ coroutine thì vẫn ném tiếp như bình thường. */
suspend fun <T> loadCatching(block: suspend () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

/** Trang con không đọc được dữ liệu: nói rõ chuyện gì, cho thử lại hoặc quay lại (H9). */
@Composable
fun LoadErrorBox(onRetry: () -> Unit, onBack: (() -> Unit)?, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Mascot(MascotPose.OOPS, size = 132.dp, entrance = true)
        Text(stringResource(R.string.page_loi_tieu_de), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(
            stringResource(R.string.page_loi_noi_dung),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.widthIn(max = 420.dp)
        )
        NeoButton(stringResource(R.string.common_thu_lai), onRetry)
        if (onBack != null) TextButton(onClick = onBack) { Text(stringResource(R.string.common_quay_lai)) }
    }
}

/**
 * Hỏi trước khi rời một lượt làm bài đang dở (H3). Hai nút cùng kiểu chữ, không nút nào bị làm mờ
 * để kéo người học về một phía; "Làm tiếp" đứng ở chỗ nút xác nhận vì đó là lựa chọn an toàn.
 */
@Composable
fun LeaveGuardDialog(title: String, body: String, onStay: () -> Unit, onLeave: () -> Unit) {
    AlertDialog(
        onDismissRequest = onStay,
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = { TextButton(onClick = onStay) { Text(stringResource(R.string.guard_lam_tiep)) } },
        dismissButton = { TextButton(onClick = onLeave) { Text(stringResource(R.string.guard_thoat)) } }
    )
}

/**
 * Khung chờ có cùng hình dạng với trang thật (H1): một dòng tiêu đề, một thẻ lớn và vài thẻ nhỏ.
 * Nhấp nháy nhẹ; tắt hiệu ứng thì đứng yên.
 */
@Composable
fun SkeletonPage(modifier: Modifier = Modifier, blocks: List<Dp> = listOf(168.dp, 132.dp, 200.dp)) {
    val label = stringResource(R.string.common_dang_tai)
    val still = LocalInspectionMode.current || rememberReduceMotion()
    val pulse = if (still) 0.7f else {
        val t = rememberInfiniteTransition(label = "skeleton")
        t.animateFloat(0.45f, 0.9f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "pulse").value
    }
    val fill = MaterialTheme.colorScheme.surfaceVariant
    Column(
        modifier.fillMaxSize().padding(16.dp).alpha(pulse).semantics { contentDescription = label },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        val column = Modifier.widthIn(max = 640.dp).fillMaxWidth()
        Row(column, verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.size(56.dp).clip(CircleShape).background(fill))
            Spacer(Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Spacer(Modifier.width(160.dp).height(18.dp).clip(HanPathShapes.control).background(fill))
                Spacer(Modifier.width(110.dp).height(12.dp).clip(HanPathShapes.control).background(fill))
            }
        }
        blocks.forEach { h -> Spacer(column.height(h).clip(HanPathShapes.card).background(fill)) }
    }
}

@HanPathPreviews
@Composable
internal fun PageErrorPreview() {
    PreviewSurface { LoadErrorBox(onRetry = {}, onBack = {}) }
}

@HanPathPreviews
@Composable
internal fun SkeletonPreview() {
    PreviewSurface { SkeletonPage() }
}
