package com.hust.hanpath.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hust.hanpath.data.prefs.UserPreferencesRepository
import com.hust.hanpath.data.repository.Clock
import com.hust.hanpath.data.repository.ProgressRepository
import com.hust.hanpath.data.repository.StudyRepository
import com.hust.hanpath.data.repository.VocabularyRepository
import com.hust.hanpath.domain.model.Word
import com.hust.hanpath.domain.curriculum.Curriculum
import com.hust.hanpath.domain.stats.StudyStats
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

/** Một cột trong biểu đồ 7 ngày; [day] là chỉ số ngày, nhãn "T2…CN" lấy từ strings.xml khi vẽ. */
data class DayBar(val day: Long, val count: Int, val isToday: Boolean)

/** Bài học gợi ý tiếp theo. */
sealed interface NextStep {
    data class Course(val unit: Int, val title: String) : NextStep
    data class Lesson(val level: Int, val index: Int) : NextStep
}

/** Toàn bộ trạng thái màn hình Hôm nay trong một đối tượng (UiState, Bài 7). */
data class TodayUiState(
    val isLoading: Boolean = true,
    val dueCount: Int = 0,
    val streak: Int = 0,
    val learnedWords: Int = 0,
    val todayReviews: Int = 0,
    val todayNewWords: Int = 0,
    val dailyGoal: Int = 15,
    val week: List<DayBar> = emptyList(),
    val nextStep: NextStep = NextStep.Course(1, Curriculum.UNIT_INFO.getValue(1).chuDe),
    val nextLesson: NextStep.Lesson = NextStep.Lesson(1, 0),
    /** Bài gợi ý đã được mở và làm dở chưa: chưa thì nút ghi "Bắt đầu bài …", rồi thì "Học tiếp". */
    val nextStarted: Boolean = false,
    /** Tên người học tự đặt trong Cài đặt (rỗng = không gọi tên). */
    val userName: String = "",
    /** Buổi trong ngày, để Bao chào cho hợp lúc. */
    val partOfDay: PartOfDay = PartOfDay.MORNING,
    /** Một từ HSK 1–2 đổi mỗi ngày. */
    val wordOfDay: Word? = null
)

/** Buổi trong ngày theo giờ máy. */
enum class PartOfDay {
    MORNING, NOON, AFTERNOON, EVENING, NIGHT;

    companion object {
        fun of(hour: Int): PartOfDay = when (hour) {
            in 5..10 -> MORNING
            in 11..13 -> NOON
            in 14..17 -> AFTERNOON
            in 18..21 -> EVENING
            else -> NIGHT
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModel(
    studyRepository: StudyRepository,
    progressRepository: ProgressRepository,
    preferencesRepository: UserPreferencesRepository,
    vocabularyRepository: VocabularyRepository,
    private val clock: Clock = Clock.System
) : ViewModel() {

    /** Thời điểm "bây giờ" — cập nhật mỗi khi màn hình hiện lại để đếm đúng số thẻ đến hạn. */
    private val now = MutableStateFlow(clock.now())

    private val dueCount = combine(now, preferencesRepository.preferences) { n, p -> n to p.reviewSkills }
        .flatMapLatest { (n, skills) -> studyRepository.dueCount(n, skills) }

    /** Từ của hôm nay: chỉ tính lại khi sang ngày mới (distinctUntilChanged). */
    private val wordOfDay = now
        .map { StudyStats.dayIndex(it, java.util.TimeZone.getDefault().getOffset(it)) }
        .distinctUntilChanged()
        .map { day ->
            val words = vocabularyRepository.levelWords(if (day % 2 == 0L) 1 else 2)
            words.getOrNull(StudyStats.wordOfDayIndex(day, words.size))
        }
        .onStart { emit(null) }

    private val activity = combine(
        studyRepository.studyDays(),
        studyRepository.learnedWordCount(),
        preferencesRepository.preferences,
        now
    ) { days, learned, prefs, n ->
        val today = StudyStats.dayIndex(n, java.util.TimeZone.getDefault().getOffset(n))
        val byDay = days.associate { it.day to it.reviews }
        val studied = days.filter { it.reviews > 0 || it.newWords > 0 }.map { it.day }.toSet()
        val todayRow = days.firstOrNull { it.day == today }
        val hour = java.util.Calendar.getInstance().apply { timeInMillis = n }.get(java.util.Calendar.HOUR_OF_DAY)
        TodayUiState(
            isLoading = false,
            userName = prefs.displayName,
            partOfDay = PartOfDay.of(hour),
            streak = StudyStats.streak(studied, today),
            learnedWords = learned,
            todayReviews = todayRow?.reviews ?: 0,
            todayNewWords = todayRow?.newWords ?: 0,
            dailyGoal = prefs.dailyGoal,
            week = StudyStats.lastNDays(byDay, today, 7).map { (day, count) ->
                DayBar(day, count, day == today)
            }
        )
    }

    val uiState: StateFlow<TodayUiState> = combine(
        activity,
        dueCount,
        progressRepository.units(),
        progressRepository.allLessons(),
        wordOfDay
    ) { base, due, units, lessons, word ->
        val next = Curriculum.nextUnit(units.mapValues { it.value.bestScore })
        val last = lessons.firstOrNull()
        val nextLesson = if (last == null) NextStep.Lesson(1, 0)
        else NextStep.Lesson(last.level, last.lessonIndex + 1)
        base.copy(
            dueCount = due,
            nextStep = if (next != null) NextStep.Course(next, Curriculum.UNIT_INFO[next]?.chuDe.orEmpty())
            else nextLesson,
            nextLesson = nextLesson,
            nextStarted = next != null && units[next]?.let { p ->
                p.vocabDone || p.grammarDone || p.practiceDone || p.attempts > 0
            } == true,
            wordOfDay = word
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodayUiState()
    )

    fun refresh() {
        now.value = clock.now()
    }
}
