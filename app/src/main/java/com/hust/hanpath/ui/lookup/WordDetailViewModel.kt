package com.hust.hanpath.ui.lookup

import kotlinx.coroutines.flow.catch
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hust.hanpath.data.local.BookmarkEntity
import com.hust.hanpath.data.repository.ContentRepository
import com.hust.hanpath.data.repository.ProgressRepository
import com.hust.hanpath.data.repository.StudyRepository
import com.hust.hanpath.data.repository.VocabularyRepository
import com.hust.hanpath.domain.model.ExampleSentence
import com.hust.hanpath.domain.model.Word
import com.hust.hanpath.domain.srs.SrsCard
import com.hust.hanpath.ui.navigation.Routes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WordDetailUiState(
    val isLoading: Boolean = true,
    val loadError: Boolean = false,
    val word: Word? = null,
    val examples: List<ExampleSentence> = emptyList(),
    val bookmark: BookmarkEntity? = null,
    val cards: List<SrsCard> = emptyList()
) {
    val isLearned: Boolean get() = cards.isNotEmpty()
}

/** Chi tiết một từ: nghĩa, cấu tạo chữ, câu ví dụ, trạng thái ôn tập và sổ tay (thêm/sửa/xoá trong Room). */
@OptIn(ExperimentalCoroutinesApi::class)
class WordDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val vocabularyRepository: VocabularyRepository,
    private val contentRepository: ContentRepository,
    private val studyRepository: StudyRepository,
    private val progressRepository: ProgressRepository
) : ViewModel() {

    private val wordId = MutableStateFlow(savedStateHandle.get<String>(Routes.ARG_WORD_ID))
    /** Tăng lên mỗi lần bấm Thử lại để đọc lại từ đầu. */
    private val attempt = MutableStateFlow(0)

    val uiState: StateFlow<WordDetailUiState> = combine(wordId.filterNotNull(), attempt) { id, _ -> id }.flatMapLatest { id ->
        val examples = flow { emit(contentRepository.examples(id)) }.onStart { emit(emptyList()) }
        combine(
            vocabularyRepository.observeWord(id),
            examples,
            progressRepository.observeBookmark(id),
            studyRepository.cardsForWord(id)
        ) { word, ex, bookmark, cards ->
            WordDetailUiState(isLoading = false, word = word, examples = ex, bookmark = bookmark, cards = cards)
        }.catch { emit(WordDetailUiState(isLoading = false, loadError = true)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WordDetailUiState())

    fun retry() {
        attempt.value++
    }

    /** Dùng khi màn chi tiết nằm cạnh danh sách (màn hình rộng): đổi từ đang xem. */
    fun select(id: String) {
        wordId.value = id
    }

    fun toggleBookmark() {
        val state = uiState.value
        val word = state.word ?: return
        viewModelScope.launch {
            val current = state.bookmark
            if (current == null) progressRepository.addBookmark(word.id)
            else progressRepository.removeBookmark(current)
        }
    }

    fun saveNote(note: String) {
        val bookmark = uiState.value.bookmark ?: return
        viewModelScope.launch { progressRepository.updateBookmarkNote(bookmark, note.trim()) }
    }

    fun addToReview() {
        val word = uiState.value.word ?: return
        viewModelScope.launch { studyRepository.learnWords(listOf(word.id)) }
    }
}
