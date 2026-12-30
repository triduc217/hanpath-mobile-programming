package com.hust.hanpath.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hust.hanpath.data.prefs.UserPreferences
import com.hust.hanpath.data.prefs.UserPreferencesRepository
import com.hust.hanpath.data.repository.VocabularyRepository
import com.hust.hanpath.platform.SpeechPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SeedState {
    data class Loading(val progress: Float) : SeedState
    data object Ready : SeedState
    /** [message] là lỗi kỹ thuật từ hệ thống (có thể null), hiện kèm câu báo lỗi trong strings.xml. */
    data class Failed(val message: String?) : SeedState
}

/**
 * ViewModel gốc: chuẩn bị dữ liệu lần đầu (nạp từ vựng vào Room) và cung cấp cài đặt giao diện.
 * Tồn tại qua xoay màn hình nên không nạp lại dữ liệu khi Activity bị tạo lại (Bài 7).
 */
class RootViewModel(
    private val vocabularyRepository: VocabularyRepository,
    preferencesRepository: UserPreferencesRepository,
    speechPlayer: SpeechPlayer
) : ViewModel() {

    private val _seedState = MutableStateFlow<SeedState>(SeedState.Loading(0f))
    val seedState: StateFlow<SeedState> = _seedState.asStateFlow()

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferences
        .onEach { speechPlayer.rate = it.speechRate }
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    init {
        seed()
    }

    fun seed() {
        _seedState.value = SeedState.Loading(0f)
        viewModelScope.launch {
            _seedState.value = try {
                vocabularyRepository.ensureSeeded { p -> _seedState.value = SeedState.Loading(p) }
                SeedState.Ready
            } catch (e: Exception) {
                SeedState.Failed(e.message)
            }
        }
    }
}
