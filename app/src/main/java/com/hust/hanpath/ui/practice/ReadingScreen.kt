package com.hust.hanpath.ui.practice

import com.hust.hanpath.ui.components.LoadErrorBox
import com.hust.hanpath.ui.components.loadCatching
import androidx.compose.animation.AnimatedVisibility
import com.hust.hanpath.ui.components.MascotPose
import com.hust.hanpath.domain.model.ReadingWord
import com.hust.hanpath.domain.model.ReadingSentence
import com.hust.hanpath.ui.preview.PreviewSurface
import com.hust.hanpath.ui.preview.HanPathPreviews
import com.hust.hanpath.ui.components.levelName
import com.hust.hanpath.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hust.hanpath.data.repository.ContentRepository
import com.hust.hanpath.domain.model.Reading
import com.hust.hanpath.ui.AppViewModelProvider
import com.hust.hanpath.ui.components.HanPathTopBar
import com.hust.hanpath.ui.components.LoadingBox
import com.hust.hanpath.ui.components.MessageBox
import com.hust.hanpath.ui.components.NeoCard
import com.hust.hanpath.ui.components.SpeakButton
import com.hust.hanpath.ui.components.Tag
import com.hust.hanpath.ui.navigation.Routes
import com.hust.hanpath.ui.theme.HanziStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ReadingUiState {
    data object Loading : ReadingUiState
    data class Success(val reading: Reading) : ReadingUiState
    data object NotFound : ReadingUiState
    /** Không đọc được dữ liệu bài đọc (review 1.7). */
    data object Error : ReadingUiState
}

class ReadingViewModel(
    savedStateHandle: SavedStateHandle,
    private val contentRepository: ContentRepository
) : ViewModel() {
    private val id: String = checkNotNull(savedStateHandle[Routes.ARG_READING_ID])
    private val _uiState = MutableStateFlow<ReadingUiState>(ReadingUiState.Loading)
    val uiState: StateFlow<ReadingUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun retry() = load()

    private fun load() {
        _uiState.value = ReadingUiState.Loading
        viewModelScope.launch {
            _uiState.value = loadCatching { contentRepository.reading(id) }.fold(
                onSuccess = { r -> r?.let { ReadingUiState.Success(it) } ?: ReadingUiState.NotFound },
                onFailure = { ReadingUiState.Error }
            )
        }
    }
}

/** Bài đọc phân cấp: mỗi câu nghe được, bấm vào câu để xem pinyin và nghĩa từng từ. */
@Composable
fun ReadingRoute(
    onBack: () -> Unit,
    viewModel: ReadingViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ReadingScreen(state, onBack, onRetry = viewModel::retry)
}

@Composable
fun ReadingScreen(state: ReadingUiState, onBack: () -> Unit, onRetry: () -> Unit = {}) {
    // Trạng thái thuần giao diện (bật chú giải) giữ ở đây, còn qua xoay màn hình nhờ rememberSaveable (Bài 7).
    var showAll by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        topBar = {
            HanPathTopBar((state as? ReadingUiState.Success)?.reading?.title ?: stringResource(R.string.reading_bai_doc), onBack) {
                Text(stringResource(R.string.reading_chu_giai), style = MaterialTheme.typography.labelMedium)
                Switch(checked = showAll, onCheckedChange = { showAll = it }, modifier = Modifier.padding(horizontal = 8.dp))
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        when (val s = state) {
            ReadingUiState.Loading -> LoadingBox(Modifier.padding(innerPadding))
            ReadingUiState.Error -> LoadErrorBox(onRetry = onRetry, onBack = onBack, modifier = Modifier.padding(innerPadding))
            ReadingUiState.NotFound -> MessageBox(stringResource(R.string.reading_khong_tim_thay_bai_doc), stringResource(R.string.reading_bai_nay_khong_con_trong), Modifier.padding(innerPadding), stringResource(R.string.common_quay_lai), onBack, pose = MascotPose.OOPS)
            is ReadingUiState.Success -> {
                val r = s.reading
                LazyColumn(
                    modifier = Modifier.padding(innerPadding).fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    item {
                        Column(Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(r.title, style = HanziStyle.large)
                                    Text(r.titlePinyin, style = MaterialTheme.typography.bodyMedium)
                                }
                                Tag(levelName(r.level))
                            }
                            Text(
                                stringResource(R.string.reading_bam_vao_mot_cau_de),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    itemsIndexed(r.sentences) { i, sentence ->
                        var open by rememberSaveable(r.id, i) { mutableStateOf(false) }
                        NeoCard(
                            modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                            onClick = { open = !open },
                            onClickLabel = if (open) stringResource(R.string.reading_an_chu_giai) else stringResource(R.string.reading_xem_chu_giai),
                            shadow = 2.dp,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(sentence.hanzi, style = HanziStyle.body, modifier = Modifier.weight(1f))
                                SpeakButton(sentence.hanzi, isWord = false)
                            }
                            AnimatedVisibility(open || showAll) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    sentence.words.forEach { w ->
                                        Text(
                                            "${w.hanzi}  ${w.pinyin}" + if (w.meaning.isNotBlank()) " — ${w.meaning}" else "",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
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
internal fun ReadingPreview() {
    PreviewSurface {
        ReadingScreen(
            state = ReadingUiState.Success(
                Reading(
                    id = "r1", level = 1, title = "我的家", titlePinyin = "Wǒ de jiā", charCount = 24,
                    sentences = listOf(
                        ReadingSentence(
                            "我家有四口人。", emptyList(),
                            listOf(ReadingWord("我", "wǒ", "tôi"), ReadingWord("家", "jiā", "nhà"), ReadingWord("四", "sì", "bốn"))
                        ),
                        ReadingSentence("爸爸是老师。", emptyList(), listOf(ReadingWord("爸爸", "bàba", "bố"), ReadingWord("老师", "lǎoshī", "giáo viên")))
                    )
                )
            ),
            onBack = {}
        )
    }
}
