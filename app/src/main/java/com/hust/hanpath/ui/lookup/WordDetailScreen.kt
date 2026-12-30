package com.hust.hanpath.ui.lookup

import com.hust.hanpath.ui.components.LoadErrorBox
import com.hust.hanpath.domain.text.readableDecomposition
import android.content.ActivityNotFoundException
import com.hust.hanpath.ui.components.HanziTile
import com.hust.hanpath.ui.theme.HanPathShapes
import com.hust.hanpath.ui.components.MascotPose
import androidx.compose.ui.platform.LocalResources
import com.hust.hanpath.ui.components.StrokeOrderGifs
import com.hust.hanpath.domain.srs.Skill
import com.hust.hanpath.domain.srs.SrsCard
import com.hust.hanpath.ui.preview.PreviewData
import com.hust.hanpath.ui.preview.PreviewSurface
import com.hust.hanpath.ui.preview.HanPathPreviews
import androidx.core.net.toUri
import com.hust.hanpath.ui.components.labelRes
import com.hust.hanpath.ui.components.levelName
import androidx.compose.ui.res.stringResource
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hust.hanpath.R
import com.hust.hanpath.domain.model.Word
import com.hust.hanpath.domain.srs.SrsEngine
import com.hust.hanpath.ui.AppViewModelProvider
import com.hust.hanpath.ui.components.ExampleRow
import com.hust.hanpath.ui.components.HanPathTopBar
import com.hust.hanpath.ui.components.LoadingBox
import com.hust.hanpath.ui.components.MessageBox
import com.hust.hanpath.ui.components.NeoButton
import com.hust.hanpath.ui.components.NeoButtonKind
import com.hust.hanpath.ui.components.NeoCard
import com.hust.hanpath.ui.components.SectionTitle
import com.hust.hanpath.ui.components.SpeakButton
import com.hust.hanpath.ui.components.StrokeOrderPanel
import com.hust.hanpath.ui.components.Tag
import com.hust.hanpath.ui.theme.HanPathTheme
import com.hust.hanpath.ui.theme.HanziStyle

/**
 * [wordId] = null: lấy id từ route (màn hình riêng). Khác null: đang hiện cạnh danh sách tra cứu.
 */
@Composable
fun WordDetailRoute(
    wordId: String? = null,
    onBack: (() -> Unit)?,
    viewModel: WordDetailViewModel = viewModel(
        key = wordId?.let { "word-pane" },
        factory = AppViewModelProvider.Factory
    )
) {
    LaunchedEffect(wordId) { if (wordId != null) viewModel.select(wordId) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val resources = LocalResources.current

    WordDetailScreen(
        state = state,
        onBack = onBack,
        onToggleBookmark = viewModel::toggleBookmark,
        onSaveNote = viewModel::saveNote,
        onAddToReview = viewModel::addToReview,
        onRetry = viewModel::retry,
        onShare = { word ->
            // Intent ngầm định ACTION_SEND: Android hiện bảng chọn ứng dụng để chia sẻ (Bài 7).
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, resources.getString(R.string.detail_x_hoc_cung, word.hanzi, word.pinyin, word.meaning))
            }
            context.startActivity(Intent.createChooser(send, resources.getString(R.string.detail_chia_se_tu, word.hanzi)))
        },
        onOpenWeb = { word ->
            // Intent ngầm định ACTION_VIEW mở trình duyệt tới từ điển MDBG.
            val uri = "https://www.mdbg.net/chinese/dictionary?wdqb=${Uri.encode(word.hanzi)}".toUri()
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
            } catch (e: ActivityNotFoundException) {
                // Máy không có trình duyệt: bỏ qua.
            }
        }
    )
}

/** [onBack] = null khi màn hình nằm cạnh danh sách tra cứu (máy tính bảng), lúc đó không cần nút quay lại. */
@Composable
fun WordDetailScreen(
    state: WordDetailUiState,
    onBack: (() -> Unit)?,
    onToggleBookmark: () -> Unit,
    onSaveNote: (String) -> Unit,
    onAddToReview: () -> Unit,
    onShare: (Word) -> Unit,
    onOpenWeb: (Word) -> Unit,
    onRetry: () -> Unit = {}
) {
    Scaffold(
        topBar = {
            HanPathTopBar(state.word?.hanzi ?: stringResource(R.string.detail_chi_tiet_tu), onBack) {
                state.word?.let { word ->
                    IconButton(onClick = onToggleBookmark) {
                        Icon(
                            painterResource(if (state.bookmark != null) R.drawable.ic_bookmark else R.drawable.ic_bookmark_border),
                            contentDescription = if (state.bookmark != null) stringResource(R.string.detail_bo_khoi_so_tay) else stringResource(R.string.detail_luu_vao_so_tay)
                        )
                    }
                    IconButton(onClick = { onShare(word) }) {
                        Icon(painterResource(R.drawable.ic_share), contentDescription = stringResource(R.string.detail_chia_se_tu_2))
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        val word = state.word
        when {
            state.isLoading -> LoadingBox(Modifier.padding(innerPadding))
            state.loadError -> LoadErrorBox(onRetry = onRetry, onBack = onBack, modifier = Modifier.padding(innerPadding))
            word == null -> MessageBox(stringResource(R.string.detail_khong_tim_thay_tu), stringResource(R.string.detail_tu_nay_khong_co_trong), Modifier.padding(innerPadding), pose = MascotPose.OOPS)
            else -> Column(
                Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                WordDetailContent(
                    state = state,
                    word = word,
                    onSaveNote = onSaveNote,
                    onAddToReview = onAddToReview,
                    onOpenWeb = { onOpenWeb(word) },
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun WordDetailContent(
    state: WordDetailUiState,
    word: Word,
    onSaveNote: (String) -> Unit,
    onAddToReview: () -> Unit,
    onOpenWeb: () -> Unit,
    modifier: Modifier
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NeoCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (word.order >= 0) Tag(levelName(word.level))
                Spacer(Modifier.weight(1f))
                SpeakButton(word.hanzi)
                SpeakButton(word.hanzi, slow = true)
            }
            HanziTile(word.hanzi, stringResource(R.string.word_doc_la, word.hanzi, word.pinyin), imageWordId = word.id)
            if (word.traditional != word.hanzi) {
                Text(stringResource(R.string.detail_phon_the, word.traditional), style = MaterialTheme.typography.bodyMedium)
            }
            Text(word.pinyin, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(6.dp))
            Text(word.meaning, style = MaterialTheme.typography.bodyLarge)
            if (word.meaningVi.isNotBlank() && word.meaningEn.isNotBlank()) {
                Text(word.meaningEn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        if (word.chars.isNotEmpty()) {
            SectionTitle(stringResource(R.string.detail_cau_tao_chu))
            NeoCard {
                word.chars.forEach { c ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                        Text(c.char, style = HanziStyle.large, modifier = Modifier.padding(end = 12.dp))
                        Column(Modifier.weight(1f)) {
                            if (c.radical.isNotBlank()) Text(stringResource(R.string.detail_bo_thu, c.radical), style = MaterialTheme.typography.bodyMedium)
                            val parts = readableDecomposition(c.decomposition)
                            if (parts.isNotBlank()) Text(stringResource(R.string.detail_cau_tao, parts), style = MaterialTheme.typography.bodyMedium)
                            if (c.explain.isNotBlank()) Text(c.explain, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        SectionTitle(stringResource(R.string.detail_thu_tu_net))
        StrokeOrderPanel(word.hanzi)

        // Ảnh động từ Wikimedia Commons: mục này tự ẩn nếu không chữ nào trong từ có ảnh.
        StrokeOrderGifs(word.hanzi)

        if (state.examples.isNotEmpty()) {
            SectionTitle(stringResource(R.string.detail_cau_vi_du))
            NeoCard { state.examples.forEach { ExampleRow(it, Modifier.padding(vertical = 4.dp)) } }
        }

        SectionTitle(stringResource(R.string.common_on_tap))
        NeoCard {
            if (!state.isLearned) {
                Text(stringResource(R.string.detail_tu_nay_chua_co_trong), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                NeoButton(stringResource(R.string.detail_them_vao_on_tap), onAddToReview)
            } else {
                val now = System.currentTimeMillis()
                state.cards.sortedBy { it.skill.ordinal }.forEach { card ->
                    val days = ((card.due - now) / SrsEngine.DAY_MS).toInt()
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                        Text(stringResource(card.skill.labelRes()), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        Text(
                            when {
                                card.due <= now -> stringResource(R.string.detail_den_han)
                                days == 0 -> stringResource(R.string.detail_hom_nay)
                                else -> stringResource(R.string.detail_sau_ngay, days)
                            } + if (SrsEngine.isMature(card)) stringResource(R.string.detail_mature_suffix) else "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (card.due <= now) HanPathTheme.colors.badText else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        state.bookmark?.let { bookmark ->
            SectionTitle(stringResource(R.string.detail_ghi_chu_trong_so_tay))
            var note by rememberSaveable(bookmark.wordId) { mutableStateOf(bookmark.note) }
            NeoCard {
                OutlinedTextField(
                    shape = HanPathShapes.input,
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.detail_ghi_chu_cua_ban)) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
                Spacer(Modifier.height(8.dp))
                NeoButton(stringResource(R.string.detail_luu_ghi_chu), onClick = { onSaveNote(note) }, enabled = note.trim() != bookmark.note, kind = NeoButtonKind.SECONDARY)
            }
        }

        NeoButton(stringResource(R.string.detail_tra_them_tren_mdbg), onOpenWeb, kind = NeoButtonKind.SECONDARY, icon = R.drawable.ic_open_in_new)
    }
}

@HanPathPreviews
@Composable
internal fun WordDetailPreview() {
    PreviewSurface {
        WordDetailScreen(
            state = WordDetailUiState(
                isLoading = false, word = PreviewData.student, examples = listOf(PreviewData.example),
                cards = listOf(SrsCard(PreviewData.student.id, Skill.READ, intervalDays = 3, due = 0, updated = 0))
            ),
            onBack = {}, onToggleBookmark = {}, onSaveNote = {}, onAddToReview = {}, onShare = {}, onOpenWeb = {}
        )
    }
}
