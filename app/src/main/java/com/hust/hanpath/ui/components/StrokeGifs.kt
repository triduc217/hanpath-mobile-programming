package com.hust.hanpath.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.ui.draw.clip
import com.hust.hanpath.ui.theme.HanPathShapes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Size
import com.hust.hanpath.R
import com.hust.hanpath.data.remote.StrokeImages
import com.hust.hanpath.domain.text.TextUtils
import com.hust.hanpath.ui.theme.HanPathTheme

/**
 * Ảnh động thứ tự nét của từng chữ trong từ, tải từ Wikimedia Commons bằng Coil (Bài 8).
 *
 * Commons không có ảnh cho mọi chữ, nên ảnh nào tải lỗi thì bỏ đi; cả mục (tiêu đề, ảnh, nguồn)
 * chỉ hiện khi có ít nhất một ảnh tải được. Coil tự tải ở luồng nền, lưu đệm trong bộ nhớ và trên đĩa,
 * nên lần sau mở lại không cần mạng.
 */
@Composable
fun StrokeOrderGifs(text: String, modifier: Modifier = Modifier) {
    // Trong @Preview không có mạng: không vẽ gì.
    if (LocalInspectionMode.current) return
    val chars = remember(text) { TextUtils.hanChars(text).distinct() }
    val loaded = remember(text) { mutableStateListOf<String>() }
    val failed = remember(text) { mutableStateListOf<String>() }
    if (chars.isEmpty() || failed.size == chars.size) return

    Column(modifier.animateContentSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (loaded.isNotEmpty()) SectionTitle(stringResource(R.string.gif_title))
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            chars.filterNot { it in failed }.forEach { ch ->
                StrokeGif(
                    hanChar = ch,
                    shown = ch in loaded,
                    onLoaded = { if (ch !in loaded) loaded += ch },
                    onFailed = { if (ch !in failed) failed += ch }
                )
            }
        }
        if (loaded.isNotEmpty()) {
            Text(
                stringResource(R.string.gif_credit),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StrokeGif(hanChar: String, shown: Boolean, onLoaded: () -> Unit, onFailed: () -> Unit) {
    // Chưa tải xong thì giữ ô rất nhỏ và trong suốt, để không hiện khung trống cho chữ không có ảnh.
    val box = if (shown) {
        Modifier
            .size(120.dp)
            // Ảnh gốc nét đen trên nền trắng, nên giữ nền trắng cả khi app ở chế độ tối.
            .clip(HanPathShapes.control)
            .background(Color.White)
            .border(2.dp, HanPathTheme.colors.line, HanPathShapes.control)
    } else {
        Modifier.size(1.dp).alpha(0f)
    }
    Box(box) {
        AsyncImage(
            model = ImageRequest.Builder(LocalPlatformContext.current)
                .data(StrokeImages.orderGifUrl(hanChar))
                // Tải theo kích thước gốc của ảnh, không phụ thuộc ô 1dp lúc đang chờ.
                .size(Size.ORIGINAL)
                .crossfade(true)
                .build(),
            contentDescription = stringResource(R.string.gif_description, hanChar),
            contentScale = ContentScale.Fit,
            onSuccess = { onLoaded() },
            onError = { onFailed() },
            modifier = Modifier.fillMaxSize().padding(4.dp)
        )
    }
}
