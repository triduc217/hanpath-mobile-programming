package com.hust.hanpath.ui.practice

import kotlinx.coroutines.flow.catch
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hust.hanpath.data.local.ExamResultEntity
import com.hust.hanpath.data.repository.ContentRepository
import com.hust.hanpath.data.repository.ProgressRepository
import com.hust.hanpath.domain.exam.ExamRound
import com.hust.hanpath.domain.model.ExamSet
import com.hust.hanpath.domain.model.Reading
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

data class ExamSetCard(val set: ExamSet, val best: ExamResultEntity?)

/** Một phần thi (Nghe / Đọc / Viết) và các dạng đề thuộc phần đó. */
data class PracticeSection(val skill: String, val sets: List<ExamSetCard>)

data class PracticeUiState(
    val level: Int = 1,
    val isLoading: Boolean = true,
    val loadError: Boolean = false,
    /** Các phần theo thứ tự đề HSK thật: Nghe → Đọc → Viết. */
    val sections: List<PracticeSection> = emptyList(),
    /** Số câu của đề tổng hợp (ước lượng từ các dạng đề) và điểm tốt nhất của nó. */
    val mixedCount: Int = 0,
    val mixedBest: ExamResultEntity? = null,
    val readings: List<Reading> = emptyList()
) {
    val isEmpty: Boolean get() = !isLoading && !loadError && sections.isEmpty() && readings.isEmpty()
}

/**
 * Luyện thi theo cấp: đề tổng hợp, các dạng đề chia theo phần thi, và bài đọc phân cấp.
 * Đổi cấp thì flatMapLatest huỷ lần tải cũ và tải dữ liệu của cấp mới (toán tử Flow ở Bài 9).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PracticeViewModel(
    private val contentRepository: ContentRepository,
    private val progressRepository: ProgressRepository
) : ViewModel() {

    private val level = MutableStateFlow(1)
    /** Tăng lên mỗi lần bấm Thử lại để đọc lại dữ liệu đề. */
    private val attempt = MutableStateFlow(0)

    val uiState: StateFlow<PracticeUiState> = combine(level, attempt) { lv, _ -> lv }.flatMapLatest { lv ->
        val loaded = flow<Pair<List<ExamSet>, List<Reading>>?> {
            emit(null)
            emit(contentRepository.examSets(lv) to contentRepository.readings().filter { it.level == lv })
        }
        combine(loaded, progressRepository.examsForLevel(lv)) { content, results ->
            if (content == null) PracticeUiState(level = lv, isLoading = true)
            else buildState(lv, content.first, content.second, results)
        }.catch { emit(PracticeUiState(level = lv, isLoading = false, loadError = true)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PracticeUiState())

    fun selectLevel(lv: Int) {
        level.value = lv
    }

    fun retry() {
        attempt.value++
    }

    companion object {
        /** Gom dạng đề theo phần thi và gắn điểm tốt nhất. Tách riêng để kiểm thử không cần ViewModel. */
        fun buildState(level: Int, sets: List<ExamSet>, readings: List<Reading>, results: List<ExamResultEntity>): PracticeUiState {
            fun best(key: String) = results.filter { it.setKey == key }
                .maxByOrNull { if (it.total == 0) 0.0 else it.correct.toDouble() / it.total }
            val sections = sets.groupBy { it.skill }
                .map { (skill, list) -> PracticeSection(skill, list.map { ExamSetCard(it, best(it.key)) }) }
                .sortedBy { ExamRound.SKILL_ORDER.indexOf(it.skill).let { i -> if (i < 0) Int.MAX_VALUE else i } }
            return PracticeUiState(
                level = level,
                isLoading = false,
                sections = sections,
                mixedCount = sets.sumOf { it.mixedShare },
                mixedBest = best(ExamRound.MIXED_KEY),
                readings = readings
            )
        }
    }
}
