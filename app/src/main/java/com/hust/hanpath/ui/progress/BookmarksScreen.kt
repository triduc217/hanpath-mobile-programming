package com.hust.hanpath.ui.progress

import androidx.compose.foundation.layout.widthIn
import com.hust.hanpath.ui.components.VocabImageSize
import com.hust.hanpath.ui.components.VocabImage
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarHost
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.clickable
import com.hust.hanpath.ui.components.MascotPose
import com.hust.hanpath.ui.preview.PreviewSurface
import com.hust.hanpath.ui.preview.HanPathPreviews
import com.hust.hanpath.ui.components.levelName
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hust.hanpath.R
import com.hust.hanpath.data.local.BookmarkEntity
import com.hust.hanpath.data.local.BookmarkedWord
import com.hust.hanpath.data.repository.Clock
import com.hust.hanpath.data.repository.ProgressRepository
import com.hust.hanpath.ui.AppViewModelProvider
import com.hust.hanpath.ui.components.HanPathTopBar
import com.hust.hanpath.ui.components.MessageBox
import com.hust.hanpath.ui.components.SpeakButton
import com.hust.hanpath.ui.components.ListSegment
import com.hust.hanpath.ui.components.Tag
import com.hust.hanpath.ui.theme.HanziStyle
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Sổ tay: đọc danh sách (Flow từ Room, JOIN 2 bảng) và xoá một mục (@Delete). */
class BookmarksViewModel(
    private val progressRepository: ProgressRepository,
    private val clock: Clock = Clock.System
) : ViewModel() {
    val bookmarks: StateFlow<List<BookmarkedWord>?> = progressRepository.bookmarks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun remove(item: BookmarkedWord) {
        viewModelScope.launch {
            progressRepository.removeBookmark(BookmarkEntity(item.id, item.note, clock.now()))
        }
    }

    /** Hoàn tác xoá: lưu lại đúng từ và ghi chú vừa xoá. */
    fun restore(item: BookmarkedWord) {
        viewModelScope.launch { progressRepository.addBookmark(item.id, item.note) }
    }
}

@Composable
fun BookmarksRoute(
    onBack: () -> Unit,
    onOpenWord: (String) -> Unit,
    onOpenLookup: () -> Unit = {},
    viewModel: BookmarksViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val items by viewModel.bookmarks.collectAsStateWithLifecycle()
    BookmarksScreen(items, onBack, onOpenWord, onRemove = viewModel::remove, onRestore = viewModel::restore, onOpenLookup = onOpenLookup)
}

/** [items] = null khi đang tải từ Room. */
@Composable
fun BookmarksScreen(
    items: List<BookmarkedWord>?,
    onBack: () -> Unit,
    onOpenWord: (String) -> Unit,
    onRemove: (BookmarkedWord) -> Unit,
    onRestore: (BookmarkedWord) -> Unit = {},
    onOpenLookup: () -> Unit = {}
) {
    // Xoá có đường lui (audit 1.6): xoá ngay cho nhanh, nhưng hiện thanh "Hoàn tác" vì ghi chú là chữ người dùng tự viết.
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val undoLabel = stringResource(R.string.bookmarks_hoan_tac)
    val removedText = stringResource(R.string.bookmarks_da_xoa)
    val removeWithUndo: (BookmarkedWord) -> Unit = { item ->
        onRemove(item)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(
                message = removedText.format(item.hanzi),
                actionLabel = undoLabel,
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) onRestore(item)
        }
    }
    Scaffold(
        topBar = { HanPathTopBar(stringResource(R.string.common_so_tay_tu), onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        val list = items
        when {
            list == null -> Unit
            list.isEmpty() -> MessageBox(
                stringResource(R.string.bookmarks_so_tay_dang_trong),
                stringResource(R.string.bookmarks_o_man_chi_tiet_tu),
                Modifier.padding(innerPadding),
                actionLabel = stringResource(R.string.bookmarks_tra_tu),
                onAction = onOpenLookup,
                pose = MascotPose.READ
            )
            else -> LazyColumn(
                modifier = Modifier.padding(innerPadding).fillMaxSize(),
                contentPadding = PaddingValues(16.dp)
            ) {
                itemsIndexed(list, key = { _, it -> it.id }) { i, item ->
                    ListSegment(i, list.size) {
                        Row(
                            Modifier.heightIn(min = 64.dp).padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                Modifier
                                    .weight(1f)
                                    .clickable(role = Role.Button, onClickLabel = stringResource(R.string.common_xem_chi_tiet, item.hanzi)) { onOpenWord(item.id) },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Ảnh (nếu có) + chữ Hán bên trái, chữ giải thích chiếm phần còn lại; cấp HSK gộp vào dòng pinyin
                                // để dòng không bị ép quá hẹp (audit 1.7).
                                VocabImage(item.id, VocabImageSize.ROW, Modifier.padding(end = 10.dp), reserveSpace = true)
                                Text(item.hanzi, style = HanziStyle.medium, modifier = Modifier.widthIn(min = 56.dp).padding(end = 10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("${item.pinyin} · ${levelName(item.level).replace(' ', '\u00A0')}", style = MaterialTheme.typography.titleSmall)
                                    Text(item.meaningVi.ifBlank { item.meaningEn }, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                                    if (item.note.isNotBlank()) {
                                        Text(stringResource(R.string.bookmarks_ghi_chu, item.note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            SpeakButton(item.hanzi)
                            IconButton(onClick = { removeWithUndo(item) }) {
                                Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.bookmarks_xoa_khoi_so_tay, item.hanzi))
                            }
                        }
                    }
                }
            }
        }
    }
}

@HanPathPreviews
@Composable
internal fun BookmarksPreview() {
    PreviewSurface {
        BookmarksScreen(
            items = listOf(
                BookmarkedWord("1-0207", "学生", "xuésheng", "học sinh", "student", 1, "dễ nhầm với 学习"),
                BookmarkedWord("hsk1-喜欢", "喜欢", "xǐhuan", "thích", "to like", 1, "")
            ),
            onBack = {}, onOpenWord = {}, onRemove = {}
        )
    }
}

@HanPathPreviews
@Composable
internal fun BookmarksEmptyPreview() {
    PreviewSurface { BookmarksScreen(items = emptyList(), onBack = {}, onOpenWord = {}, onRemove = {}) }
}
