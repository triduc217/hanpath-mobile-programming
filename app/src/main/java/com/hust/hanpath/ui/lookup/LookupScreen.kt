package com.hust.hanpath.ui.lookup

import androidx.compose.foundation.layout.widthIn
import com.hust.hanpath.ui.components.VocabImageSize
import com.hust.hanpath.ui.components.VocabImage
import androidx.compose.foundation.lazy.itemsIndexed
import com.hust.hanpath.ui.theme.HanPathShapes
import com.hust.hanpath.ui.components.MascotPose
import com.hust.hanpath.ui.preview.PreviewData
import com.hust.hanpath.ui.preview.PreviewSurface
import com.hust.hanpath.ui.preview.HanPathPreviews
import com.hust.hanpath.ui.components.levelName
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hust.hanpath.R
import com.hust.hanpath.domain.curriculum.Curriculum
import com.hust.hanpath.domain.model.Word
import com.hust.hanpath.ui.AppViewModelProvider
import com.hust.hanpath.ui.components.MessageBox
import com.hust.hanpath.ui.components.SegmentedTabs
import com.hust.hanpath.ui.components.ListSegment
import com.hust.hanpath.ui.components.ScreenTitle
import com.hust.hanpath.ui.components.Tag
import com.hust.hanpath.ui.theme.HanPathTheme
import com.hust.hanpath.ui.theme.HanziStyle

/**
 * Màn Tra cứu. Màn hình rộng (Expanded) hiện danh sách và chi tiết cạnh nhau (list–detail, Bài 7);
 * màn hình hẹp bấm vào từ thì chuyển sang màn chi tiết.
 */
@Composable
fun LookupRoute(
    isExpanded: Boolean,
    onOpenWord: (String) -> Unit,
    onOpenBookmarks: () -> Unit,
    viewModel: LookupViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }

    if (isExpanded) {
        Row(Modifier.fillMaxSize()) {
            LookupList(
                state = state,
                onQueryChange = viewModel::onQueryChange,
                onLevelChange = viewModel::onLevelChange,
                onSelect = { selectedId = it },
                onOpenBookmarks = onOpenBookmarks,
                selectedId = selectedId,
                modifier = Modifier.weight(0.45f)
            )
            VerticalDivider(color = HanPathTheme.colors.line, thickness = 2.dp)
            Box(Modifier.weight(0.55f).fillMaxHeight()) {
                val id = selectedId
                if (id == null) {
                    MessageBox(stringResource(R.string.lookup_chon_mot_tu), stringResource(R.string.lookup_chi_tiet_tu_se_hien), pose = MascotPose.READ)
                } else {
                    WordDetailRoute(wordId = id, onBack = null)
                }
            }
        }
    } else {
        LookupList(
            state = state,
            onQueryChange = viewModel::onQueryChange,
            onLevelChange = viewModel::onLevelChange,
            onSelect = onOpenWord,
            onOpenBookmarks = onOpenBookmarks,
            selectedId = null,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun LookupList(
    state: LookupUiState,
    onQueryChange: (String) -> Unit,
    onLevelChange: (Int) -> Unit,
    onSelect: (String) -> Unit,
    onOpenBookmarks: () -> Unit,
    selectedId: String?,
    modifier: Modifier = Modifier
) {
    Column(modifier) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ScreenTitle(stringResource(R.string.lookup_tra_cuu)) {
                IconButton(onClick = onOpenBookmarks) {
                    Icon(painterResource(R.drawable.ic_bookmark), contentDescription = stringResource(R.string.lookup_mo_so_tay_tu))
                }
            }
            OutlinedTextField(
                shape = HanPathShapes.input,
                value = state.query,
                onValueChange = onQueryChange,
                label = { Text(stringResource(R.string.lookup_chu_han_pinyin_hoac_nghia)) },
                placeholder = { Text(stringResource(R.string.lookup_nihao_xin_chao)) },
                singleLine = true,
                leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.lookup_xoa_chu_da_go))
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search, autoCorrectEnabled = false),
                modifier = Modifier.fillMaxWidth()
            )
            SegmentedTabs(
                options = listOf(stringResource(R.string.lookup_tat_ca)) + Curriculum.LEVELS.map { levelName(it) },
                selected = state.level,
                onSelect = onLevelChange
            )
        }
        when {
            state.query.isBlank() -> MessageBox(
                stringResource(R.string.lookup_tra_tu_hsk_1_7),
                stringResource(R.string.lookup_go_chu_han_pinyin_co),
                pose = MascotPose.READ
            )
            state.results.isEmpty() && !state.isSearching -> MessageBox(
                stringResource(R.string.lookup_khong_thay_tu_nao),
                stringResource(R.string.lookup_thu_go_ngan_hon_hoac),
                pose = MascotPose.OOPS
            )
            else -> LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                item {
                    Text(
                        if (state.results.size >= 100) stringResource(R.string.lookup_hien_100_ket_qua_dau) else stringResource(R.string.lookup_ket_qua, state.results.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                itemsIndexed(state.results, key = { _, w -> w.id }) { i, word ->
                    // Các dòng nối thành một khung, giống danh sách ở màn Học, Luyện thi, Tiến độ.
                    ListSegment(i, state.results.size, selected = word.id == selectedId) {
                        WordRow(word, onClick = { onSelect(word.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun WordRow(word: Word, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.common_xem_chi_tiet, word.hanzi), onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Ảnh minh hoạ nhỏ (bản 1.7) đứng đầu dòng giúp lướt danh sách nhận ra từ nhanh hơn; từ không có ảnh thì bỏ trống.
        VocabImage(word.id, VocabImageSize.ROW, Modifier.padding(end = 10.dp), reserveSpace = true)
        Text(word.hanzi, style = HanziStyle.medium, modifier = Modifier.widthIn(min = 64.dp).padding(end = 10.dp))
        Column(Modifier.weight(1f)) {
            Text(word.pinyin, style = MaterialTheme.typography.titleSmall)
            Text(word.meaning, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (word.order >= 0) Tag(levelName(word.level))
    }
}

@HanPathPreviews
@Composable
internal fun LookupPreview() {
    PreviewSurface {
        LookupList(
            state = LookupUiState(query = "xuesheng", results = PreviewData.words),
            onQueryChange = {}, onLevelChange = {}, onSelect = {}, onOpenBookmarks = {}, selectedId = null
        )
    }
}
