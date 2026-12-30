package com.hust.hanpath.ui.learn

import com.hust.hanpath.ui.components.loadCatching
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hust.hanpath.data.repository.ContentRepository
import com.hust.hanpath.data.repository.ProgressRepository
import com.hust.hanpath.data.repository.VocabularyRepository
import com.hust.hanpath.domain.curriculum.Curriculum
import com.hust.hanpath.domain.model.GrammarPoint
import com.hust.hanpath.domain.model.Word
import com.hust.hanpath.ui.navigation.Routes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LessonItem(val index: Int, val words: List<Word>, val score: Double?)

data class LevelUiState(
    val level: Int,
    val isLoading: Boolean = true,
    val loadError: Boolean = false,
    val lessons: List<LessonItem> = emptyList(),
    val grammar: List<GrammarPoint> = emptyList(),
    val tab: Int = 0
) {
    val doneCount: Int get() = lessons.count { it.score != null }

    /** Bài học tiếp: bài đầu tiên chưa làm; -1 khi đã xong cả cấp. */
    val currentIndex: Int get() = lessons.indexOfFirst { it.score == null }
}

/** Danh sách bài từ vựng 15 từ của một cấp và đề cương ngữ pháp của cấp đó. */
class LevelViewModel(
    savedStateHandle: SavedStateHandle,
    private val vocabularyRepository: VocabularyRepository,
    private val contentRepository: ContentRepository,
    progressRepository: ProgressRepository
) : ViewModel() {

    val level: Int = checkNotNull(savedStateHandle[Routes.ARG_LEVEL])

    private val words = MutableStateFlow<List<Word>?>(null)
    private val grammar = MutableStateFlow<List<GrammarPoint>>(emptyList())
    private val tab = MutableStateFlow(0)
    private val loadError = MutableStateFlow(false)

    val uiState: StateFlow<LevelUiState> = combine(
        words, grammar, tab, progressRepository.lessonsDone(level), loadError
    ) { w, g, t, done, failed ->
        LevelUiState(
            level = level,
            isLoading = w == null && !failed,
            loadError = failed,
            lessons = w.orEmpty().chunked(Curriculum.LESSON_SIZE).mapIndexed { i, chunk ->
                LessonItem(i, chunk, done[i])
            },
            grammar = g,
            tab = t
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LevelUiState(level))

    init {
        load()
    }

    /** Đọc từ vựng và ngữ pháp của cấp; lỗi thì màn hình hiện nút Thử lại (review 1.7). */
    fun retry() = load()

    private fun load() {
        loadError.value = false
        viewModelScope.launch {
            loadCatching { vocabularyRepository.levelWords(level) }
                .onSuccess { words.value = it }
                .onFailure { loadError.value = true }
        }
        viewModelScope.launch {
            loadCatching { contentRepository.grammarPoints(level) }.onSuccess { grammar.value = it }
        }
    }

    fun selectTab(index: Int) {
        tab.value = index
    }
}
