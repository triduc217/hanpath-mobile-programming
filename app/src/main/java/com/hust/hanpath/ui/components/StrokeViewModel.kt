package com.hust.hanpath.ui.components

import androidx.lifecycle.ViewModel
import com.hust.hanpath.R
import androidx.lifecycle.viewModelScope
import com.hust.hanpath.data.repository.StrokeRepository
import com.hust.hanpath.domain.stroke.CharStrokes
import com.hust.hanpath.domain.text.TextUtils
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import retrofit2.HttpException
import java.io.IOException

sealed interface StrokeUiState {
    data object Loading : StrokeUiState
    data class Success(val chars: List<CharStrokes>) : StrokeUiState
    data class Error(val message: UiText) : StrokeUiState
}

/**
 * Tải thứ tự nét cho từng chữ trong một từ. Các chữ tải song song bằng async/await (Bài 8),
 * có giới hạn thời gian withTimeout để không chờ mãi khi mạng chậm.
 */
class StrokeViewModel(private val repository: StrokeRepository) : ViewModel() {
    private val _uiState = MutableStateFlow<StrokeUiState>(StrokeUiState.Loading)
    val uiState: StateFlow<StrokeUiState> = _uiState.asStateFlow()

    private var loadedText: String? = null

    fun load(text: String, force: Boolean = false) {
        if (!force && text == loadedText && _uiState.value is StrokeUiState.Success) return
        loadedText = text
        _uiState.value = StrokeUiState.Loading
        viewModelScope.launch {
            _uiState.value = try {
                val chars = withTimeout(15_000L) {
                    TextUtils.hanChars(text)
                        .map { ch -> async { repository.strokes(ch) } }
                        .awaitAll()
                }
                StrokeUiState.Success(chars)
            } catch (e: IOException) {
                StrokeUiState.Error(UiText.Res(R.string.stroke_error_offline))
            } catch (e: HttpException) {
                StrokeUiState.Error(UiText.Res(R.string.stroke_error_http, e.code()))
            } catch (e: com.squareup.moshi.JsonDataException) {
                StrokeUiState.Error(UiText.Res(R.string.stroke_error_missing))
            } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
                StrokeUiState.Error(UiText.Res(R.string.stroke_error_timeout))
            }
        }
    }
}
