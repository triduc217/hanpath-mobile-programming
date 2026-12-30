package com.hust.hanpath.ui.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hust.hanpath.data.local.ExamResultEntity
import com.hust.hanpath.data.local.SkillCount
import com.hust.hanpath.data.prefs.ThemeMode
import com.hust.hanpath.data.prefs.UserPreferences
import com.hust.hanpath.data.prefs.UserPreferencesRepository
import com.hust.hanpath.data.repository.Clock
import com.hust.hanpath.data.repository.ProgressRepository
import com.hust.hanpath.data.repository.StudyRepository
import com.hust.hanpath.data.repository.VocabularyRepository
import com.hust.hanpath.domain.curriculum.Curriculum
import com.hust.hanpath.domain.srs.Skill
import com.hust.hanpath.domain.stats.StudyStats
import com.hust.hanpath.platform.SpeechPlayer
import com.hust.hanpath.ui.learn.LevelCardState
import com.hust.hanpath.ui.today.DayBar
import com.hust.hanpath.work.ReminderScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProgressStats(
    val learnedWords: Int = 0,
    val totalReviews: Int = 0,
    val accuracy: Int = 0,
    val streak: Int = 0,
    val studyDays: Int = 0,
    val week: List<DayBar> = emptyList(),
    val levels: List<LevelCardState> = emptyList(),
    val skills: List<SkillCount> = emptyList()
)

data class ProgressUiState(
    /** Chỉ true ở giá trị đầu của StateFlow, trước khi Room trả số liệu (review 1.7). */
    val isLoading: Boolean = false,
    val stats: ProgressStats = ProgressStats(),
    val exams: List<ExamResultEntity> = emptyList(),
    val bookmarkCount: Int = 0,
    val preferences: UserPreferences = UserPreferences(),
    val voiceStatus: SpeechPlayer.Status = SpeechPlayer.Status.INITIALIZING
)

/** Thống kê học tập (Room) và cài đặt (DataStore). Dùng cho màn Tiến độ và màn Hồ sơ (mỗi màn một phiên bản ViewModel). */
class ProgressViewModel(
    private val studyRepository: StudyRepository,
    vocabularyRepository: VocabularyRepository,
    private val progressRepository: ProgressRepository,
    private val preferencesRepository: UserPreferencesRepository,
    speechPlayer: SpeechPlayer,
    private val reminderScheduler: ReminderScheduler,
    private val clock: Clock = Clock.System
) : ViewModel() {

    private val stats = combine(
        studyRepository.studyDays(),
        studyRepository.learnedWordCount(),
        studyRepository.skillCounts(),
        vocabularyRepository.levelCounts(),
        studyRepository.learnedByLevel()
    ) { days, learned, skills, totals, learnedByLevel ->
        val today = clock.today()
        val reviews = days.sumOf { it.reviews }
        val correct = days.sumOf { it.correct }
        val studied = days.filter { it.reviews > 0 || it.newWords > 0 }.map { it.day }.toSet()
        ProgressStats(
            learnedWords = learned,
            totalReviews = reviews,
            accuracy = if (reviews == 0) 0 else correct * 100 / reviews,
            streak = StudyStats.streak(studied, today),
            studyDays = studied.size,
            week = StudyStats.lastNDays(days.associate { it.day to it.reviews }, today, 7)
                .map { (d, c) -> DayBar(d, c, d == today) },
            levels = Curriculum.LEVELS.map { LevelCardState(it, totals[it] ?: 0, learnedByLevel[it] ?: 0) },
            skills = skills
        )
    }

    val uiState: StateFlow<ProgressUiState> = combine(
        stats,
        progressRepository.recentExams(10),
        progressRepository.bookmarkCount(),
        preferencesRepository.preferences,
        speechPlayer.status
    ) { s, exams, bookmarks, prefs, voice ->
        ProgressUiState(stats = s, exams = exams, bookmarkCount = bookmarks, preferences = prefs, voiceStatus = voice)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProgressUiState(isLoading = true))

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setDisplayName(name: String) {
        viewModelScope.launch { preferencesRepository.setDisplayName(name) }
    }

    fun setAvatar(key: String) {
        viewModelScope.launch { preferencesRepository.setAvatar(key) }
    }

    fun setTargetLevel(level: Int) {
        viewModelScope.launch { preferencesRepository.setTargetLevel(level) }
    }

    fun setShowPinyin(show: Boolean) {
        viewModelScope.launch { preferencesRepository.setShowPinyin(show) }
    }

    fun setSpeechRate(rate: Float) {
        viewModelScope.launch { preferencesRepository.setSpeechRate(rate) }
    }

    fun setDailyGoal(goal: Int) {
        viewModelScope.launch { preferencesRepository.setDailyGoal(goal) }
    }

    fun toggleSkill(skill: Skill, enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.toggleReviewSkill(skill, enabled) }
    }

    /**
     * Bật/tắt nhắc học hằng ngày: lưu lựa chọn vào DataStore rồi đặt hoặc huỷ lịch WorkManager.
     * Gọi lại với giờ khác thì lịch cũ được thay bằng lịch mới.
     */
    fun setReminder(enabled: Boolean, hour: Int) {
        viewModelScope.launch {
            preferencesRepository.setReminder(enabled, hour)
            if (enabled) reminderScheduler.schedule(hour) else reminderScheduler.cancel()
        }
    }

    /** Xoá toàn bộ tiến độ (thẻ ôn, nhật ký, bài đã học, kết quả đề). Từ vựng và sổ tay giữ nguyên. */
    fun resetProgress() {
        viewModelScope.launch {
            studyRepository.resetAll()
            progressRepository.resetAll()
        }
    }
}
