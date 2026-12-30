package com.hust.hanpath.ui.lookup

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hust.hanpath.data.repository.VocabularyRepository
import com.hust.hanpath.domain.model.Word
import com.hust.hanpath.domain.search.SearchQuery
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class LookupUiState(
    val query: String = "",
    val level: Int = 0,
    val results: List<Word> = emptyList(),
    val isSearching: Boolean = false
)

/**
 * Tra cứu từ điển 10.969 từ.
 * Chuỗi gõ vào được lưu trong SavedStateHandle nên còn nguyên khi xoay màn hình hoặc app bị hệ thống dừng.
 * debounce + distinctUntilChanged + flatMapLatest: chỉ truy vấn Room khi người dùng ngừng gõ (Bài 9).
 */
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class LookupViewModel(
    private val savedStateHandle: SavedStateHandle,
    vocabularyRepository: VocabularyRepository
) : ViewModel() {

    private val query = savedStateHandle.getStateFlow(KEY_QUERY, "")
    private val level = savedStateHandle.getStateFlow(KEY_LEVEL, 0)

    private val results = combine(query.debounce(250), level) { q, lv -> q.trim() to lv }
        .distinctUntilChanged()
        .flatMapLatest { (q, lv) ->
            vocabularyRepository.search(SearchQuery.parse(q), lv).map { q to it }
        }

    val uiState: StateFlow<LookupUiState> = combine(query, level, results) { q, lv, (searched, list) ->
        LookupUiState(
            query = q,
            level = lv,
            results = list,
            isSearching = q.trim() != searched
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LookupUiState())

    fun onQueryChange(text: String) {
        savedStateHandle[KEY_QUERY] = text
    }

    fun onLevelChange(lv: Int) {
        savedStateHandle[KEY_LEVEL] = lv
    }

    private companion object {
        const val KEY_QUERY = "query"
        const val KEY_LEVEL = "level_filter"
    }
}
