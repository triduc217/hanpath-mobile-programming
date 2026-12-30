package com.hust.hanpath.ui.learn

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hust.hanpath.data.repository.ProgressRepository
import com.hust.hanpath.data.repository.StudyRepository
import com.hust.hanpath.data.repository.VocabularyRepository
import com.hust.hanpath.domain.curriculum.Curriculum
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

enum class UnitStatus { LOCKED, OPEN, IN_PROGRESS, PASSED }

data class UnitCardState(
    val unit: Int,
    val level: Int,
    val title: String,
    val status: UnitStatus,
    val bestScore: Double,
    val stepsDone: Int
)

data class LevelCardState(val level: Int, val totalWords: Int, val learnedWords: Int) {
    val progress: Float get() = if (totalWords == 0) 0f else learnedWords / totalWords.toFloat()
}

data class LearnUiState(
    val units: List<UnitCardState> = emptyList(),
    val levels: List<LevelCardState> = emptyList(),
    /** Chưa đọc xong Room lần đầu: màn hình hiện trạng thái đang tải thay vì một trang trống. */
    val isLoading: Boolean = false
)

class LearnViewModel(
    vocabularyRepository: VocabularyRepository,
    studyRepository: StudyRepository,
    progressRepository: ProgressRepository
) : ViewModel() {

    val uiState: StateFlow<LearnUiState> = combine(
        progressRepository.units(),
        vocabularyRepository.levelCounts(),
        studyRepository.learnedByLevel()
    ) { units, totals, learned ->
        val best = units.mapValues { it.value.bestScore }
        LearnUiState(
            units = Curriculum.UNITS.map { n ->
                val p = units[n]
                val steps = listOf(p?.vocabDone, p?.grammarDone, p?.practiceDone, (p?.attempts ?: 0) > 0)
                    .count { it == true }
                UnitCardState(
                    unit = n,
                    level = Curriculum.capOf(n).level,
                    title = Curriculum.UNIT_INFO[n]?.chuDe.orEmpty(),
                    status = when {
                        !Curriculum.isUnitUnlocked(n, best) -> UnitStatus.LOCKED
                        Curriculum.isPassed(p?.bestScore) -> UnitStatus.PASSED
                        steps > 0 -> UnitStatus.IN_PROGRESS
                        else -> UnitStatus.OPEN
                    },
                    bestScore = p?.bestScore ?: 0.0,
                    stepsDone = steps
                )
            },
            levels = Curriculum.LEVELS.map { lv ->
                LevelCardState(lv, totals[lv] ?: 0, learned[lv] ?: 0)
            }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LearnUiState(isLoading = true))
}
