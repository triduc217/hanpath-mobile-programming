package com.hust.hanpath.ui.components

import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.rotate
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.hust.hanpath.R
import com.hust.hanpath.ui.theme.HanPathMotion
import com.hust.hanpath.ui.theme.HanPathTheme

/**
 * Một khung chứa nhiều dòng (kiểu danh sách Material), dùng cho các mục ngang hàng nhau:
 * dạng đề trong một phần thi, lối tắt, lịch sử làm bài. Không lồng thẻ trong thẻ.
 */
@Composable
fun RowGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    NeoCard(modifier = modifier, contentPadding = PaddingValues(0.dp), content = content)
}

/** Đường kẻ mảnh giữa hai dòng trong [RowGroup]. */
@Composable
fun RowDivider(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .padding(start = 16.dp)
            .height(1.dp)
            .background(HanPathTheme.colors.line.copy(alpha = 0.14f))
    )
}

/**
 * Một dòng bấm được, cao tối thiểu 64dp. Khi nhấn, nền dòng sáng lên (dòng trong danh sách
 * không lún như nút: Bài 4 — phản hồi chạm phải tương ứng loại phần tử).
 */
@Composable
fun NavRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClickLabel: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    showChevron: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    // Sáng nền cả khi nhấn lẫn khi được chọn bằng bàn phím / D-pad (không dùng hiệu ứng gợn sóng mặc định).
    val focused by interaction.collectIsFocusedAsState()
    val bg by animateColorAsState(
        if (pressed || focused) HanPathTheme.colors.highlightSoft else Color.Transparent,
        HanPathMotion.state(HanPathMotion.FAST),
        label = "row"
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .background(bg)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClickLabel = onClickLabel, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        trailing?.invoke(this)
        if (showChevron) {
            Icon(
                painterResource(R.drawable.ic_arrow_forward),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}



/**
 * Một mục có thể mở ra / thu lại: dòng tiêu đề (kèm số mục) luôn hiện, nội dung chỉ hiện khi người học muốn xem.
 * Dùng để giấu bớt chữ (danh sách mục tiêu, lưu ý, nghĩa từng từ…) cho thẻ không thành một khối chữ dài.
 * Trạng thái mở giữ qua xoay màn hình (rememberSaveable), chuyển đổi có hiệu ứng (AnimatedVisibility).
 */
@Composable
fun ExpandableSection(
    title: String,
    modifier: Modifier = Modifier,
    meta: String? = null,
    initiallyExpanded: Boolean = false,
    key: String = title,
    content: @Composable ColumnScope.() -> Unit
) {
    var open by rememberSaveable(key) { mutableStateOf(initiallyExpanded) }
    val turn by animateFloatAsState(if (open) 180f else 0f, HanPathMotion.state(), label = "chevron")
    val state = stringResource(if (open) R.string.common_dang_mo else R.string.common_dang_dong)
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClick = { open = !open })
                .semantics { stateDescription = state },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            if (meta != null) {
                Text(meta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(6.dp))
            }
            Icon(
                painterResource(R.drawable.ic_expand_more),
                contentDescription = null,
                modifier = Modifier.size(24.dp).rotate(turn)
            )
        }
        AnimatedVisibility(open) {
            Column(Modifier.padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
        }
    }
}

/**
 * Một dòng của danh sách dài (LazyColumn) trông giống hệt một dòng trong [RowGroup]:
 * các dòng nối liền thành một khung có viền, bo góc ở đầu và cuối, giữa các dòng là đường kẻ mảnh.
 * Dùng cho kết quả tra cứu và sổ tay từ, để mọi danh sách trong app cùng một kiểu.
 */
@Composable
fun ListSegment(
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    content: @Composable () -> Unit
) {
    val first = index == 0
    val last = index == count - 1
    val radius = 16.dp
    val shape = RoundedCornerShape(
        topStart = if (first) radius else 0.dp, topEnd = if (first) radius else 0.dp,
        bottomStart = if (last) radius else 0.dp, bottomEnd = if (last) radius else 0.dp
    )
    val line = HanPathTheme.colors.line
    val divider = line.copy(alpha = 0.14f)
    val bg = if (selected) HanPathTheme.colors.highlightSoft else MaterialTheme.colorScheme.surface
    Box(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .drawWithContent {
                drawContent()
                val stroke = 2.dp.toPx()
                val r = radius.toPx()
                val outline = shape.createOutline(size, layoutDirection, this)
                // Hai cạnh bên (trừ phần bo góc), cạnh trên ở dòng đầu, cạnh dưới ở dòng cuối.
                val top = if (first) r else 0f
                val bottom = if (last) size.height - r else size.height
                drawRect(line, Offset(0f, top), Size(stroke, (bottom - top).coerceAtLeast(0f)))
                drawRect(line, Offset(size.width - stroke, top), Size(stroke, (bottom - top).coerceAtLeast(0f)))
                if (first) clipRect(bottom = r) { drawOutline(outline, line, style = Stroke(stroke * 2)) }
                if (last) clipRect(top = size.height - r) { drawOutline(outline, line, style = Stroke(stroke * 2)) }
                if (!last) drawRect(divider, Offset(16.dp.toPx(), size.height - 1.dp.toPx()), Size(size.width - 16.dp.toPx() - stroke, 1.dp.toPx()))
            }
    ) { content() }
}
