package com.hust.hanpath.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import com.hust.hanpath.ui.theme.HanPathMotion
import androidx.compose.runtime.getValue
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.draw.clip
import com.hust.hanpath.ui.theme.HanPathShapes
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hust.hanpath.R
import com.hust.hanpath.ui.theme.HanPathTheme

/** Thanh trên cùng của màn hình con: nút lui (Up) + tiêu đề. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HanPathTopBar(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        title = {
            Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleLarge)
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.common_quay_lai))
                }
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground
        ),
        modifier = modifier
    )
}

/**
 * Chọn một trong nhiều (thay cho tab): mỗi ô là một selectable có vai trò Tab
 * để TalkBack đọc "đã chọn / chưa chọn".
 */
@Composable
fun SegmentedTabs(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    /** Các tab đã hoàn thành: có dấu tích phía trước nhãn. */
    checked: Set<Int> = emptySet()
) {
    val colors = HanPathTheme.colors
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEachIndexed { i, label ->
            val isSelected = i == selected
            // Nền tab đổi màu có hiệu ứng (báo trạng thái chọn), hình viên thuốc theo shape lock.
            val bg by animateColorAsState(
                if (isSelected) colors.highlight else MaterialTheme.colorScheme.surface,
                HanPathMotion.state(), label = "tab"
            )
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(HanPathShapes.tag)
                    .background(bg)
                    .border(2.dp, colors.line, HanPathShapes.tag)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(i) })
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                val fg = MaterialTheme.colorScheme.onSurface
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (i in checked) {
                        Icon(painterResource(R.drawable.ic_check), contentDescription = stringResource(R.string.common_da_xong), tint = fg, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(label, style = MaterialTheme.typography.labelLarge, color = fg)
                }
            }
        }
    }
}

