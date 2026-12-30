package com.hust.hanpath.ui.practice

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hust.hanpath.data.local.ExamResultEntity
import com.hust.hanpath.data.repository.Clock
import com.hust.hanpath.data.repository.ContentRepository
import com.hust.hanpath.data.repository.ProgressRepository
import com.hust.hanpath.data.repository.StudyRepository
import com.hust.hanpath.domain.exam.ExamAnswer
import com.hust.hanpath.domain.exam.ExamGrader
import com.hust.hanpath.domain.exam.ExamQuestion
import com.hust.hanpath.domain.exam.ExamRound
import com.hust.hanpath.domain.exam.RoundItem
import com.hust.hanpath.ui.navigation.Routes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random
import com.hust.hanpath.domain.quiz.ListeningPause
import com.hust.hanpath.ui.components.loadCatching

data class ExamUiState(
    val level: Int,
    val setKey: String,
    val title: String = "",
    val isLoading: Boolean = true,
    /** Không đọc được dữ liệu đề: màn hình hiện lỗi có nút Thử lại (review 1.7). */
    val loadError: Boolean = false,
    val questions: List<ExamQuestion> = emptyList(),
    /** Phần thi của từng câu (nghe / doc / viet), cùng độ dài với [questions]. */
    val skills: List<String> = emptyList(),
    val index: Int = 0,
    /** Câu trả lời đang soạn của câu hiện tại. */
    val choice: Int? = null,
    val bool: Boolean? = null,
    val ordered: List<Int> = emptyList(),
    val typed: String = "",
    /** null = chưa chấm; true/false = kết quả câu hiện tại. */
    val result: Boolean? = null,
    val correct: Int = 0,
    val wrong: List<ExamQuestion> = emptyList(),
    /** Kết quả từng câu theo thứ tự làm; null = câu nghe bỏ qua vì "Không nghe được lúc này". */
    val results: List<Boolean?> = emptyList(),
    val finished: Boolean = false
) {
    val current: ExamQuestion? get() = questions.getOrNull(index)
    val currentSkill: String? get() = skills.getOrNull(index)
    val isMixed: Boolean get() = setKey == ExamRound.MIXED_KEY
    val isListening: Boolean get() = currentSkill == ExamViewModel.LISTEN_SKILL
    val skipped: Int get() = results.count { it == null }
    /** Số câu thật sự được chấm (không tính câu nghe bỏ qua). */
    val graded: Int get() = results.count { it != null }
    /** Đã làm ít nhất một câu mà chưa xong lượt: rời trang lúc này thì mất bài (hỏi trước). */
    val hasUnsavedWork: Boolean get() = !finished && (results.isNotEmpty() || this.result != null)

    /** Điểm theo từng phần thi (đề tổng hợp): phần → (đúng, tổng), theo thứ tự Nghe → Đọc → Viết. */
    val scoreBySkill: List<Triple<String, Int, Int>>
        get() = skills.indices.groupBy { skills[it] }
            .map { (skill, idx) -> Triple(skill, idx.count { results.getOrNull(it) == true }, idx.count { results.getOrNull(it) != null }) }
            .filter { it.third > 0 }
            .sortedBy { ExamRound.SKILL_ORDER.indexOf(it.first) }
    val canCheck: Boolean
        get() = when (current) {
            is ExamQuestion.Order -> ordered.size == (current as ExamQuestion.Order).tokens.size
            is ExamQuestion.Type -> typed.isNotBlank()
            else -> false
        }
}

/**
 * Làm một lượt đề, chấm từng câu, lưu kết quả vào Room.
 * Cách chọn câu (giữ trọn đoạn hội thoại, đề tổng hợp theo thứ tự Nghe → Đọc → Viết) nằm ở [ExamRound].
 */
class ExamViewModel(
    savedStateHandle: SavedStateHandle,
    private val contentRepository: ContentRepository,
    private val progressRepository: ProgressRepository,
    private val studyRepository: StudyRepository,
    private val random: Random = Random.Default,
    private val clock: Clock = Clock.System
) : ViewModel() {

    private val level: Int = checkNotNull(savedStateHandle[Routes.ARG_LEVEL])
    private val setKey: String = checkNotNull(savedStateHandle[Routes.ARG_SET_KEY])

    private val _uiState = MutableStateFlow(ExamUiState(level, setKey))
    val uiState: StateFlow<ExamUiState> = _uiState.asStateFlow()

    init {
        start()
    }

    fun start() {
        _uiState.value = ExamUiState(level, setKey)
        viewModelScope.launch {
            loadCatching { buildRound() }
                .onSuccess { round ->
                    val s = skipPausedListening(round, from = 0)
                    // Cả lượt chỉ còn câu nghe mà câu nghe đang tắt: kết thúc ngay, không lưu lượt 0 câu.
                    _uiState.value = if (s.questions.isNotEmpty() && s.index >= s.questions.size)
                        s.copy(index = s.questions.size - 1, finished = true) else s
                }
                .onFailure { _uiState.value = ExamUiState(level, setKey, isLoading = false, loadError = true) }
        }
    }

    private suspend fun buildRound(): ExamUiState {
        val sets = contentRepository.examSets(level)
        val items = if (setKey == ExamRound.MIXED_KEY) {
            ExamRound.mixed(sets.map { it.skill to contentRepository.examQuestions(level, it.key) }, random)
        } else {
            val skill = sets.firstOrNull { it.key == setKey }?.skill.orEmpty()
            ExamRound.pick(contentRepository.examQuestions(level, setKey), random).map { RoundItem(skill, it) }
        }
        val title = if (setKey == ExamRound.MIXED_KEY) MIXED_TITLE
        else sets.firstOrNull { it.key == setKey }?.title ?: setKey
        val skills = items.map { it.skill }
        // Người học tự chọn một dạng đề nghe: hiểu là đã nghe được, bật lại câu nghe.
        if (skills.isNotEmpty() && skills.all { it == LISTEN_SKILL }) ListeningPause.resume()
        return ExamUiState(
            level, setKey, title = title, isLoading = false,
            questions = items.map { it.question }, skills = skills
        )
    }

    // --- Soạn câu trả lời (sự kiện đi lên từ UI) ---
    fun choose(index: Int) = submit(ExamAnswer.Choice(index)) { it.copy(choice = index) }
    fun answerTrueFalse(value: Boolean) = submit(ExamAnswer.Bool(value)) { it.copy(bool = value) }

    fun addToken(tokenIndex: Int) {
        if (_uiState.value.result != null) return
        _uiState.update { if (tokenIndex in it.ordered) it else it.copy(ordered = it.ordered + tokenIndex) }
    }

    fun removeToken(tokenIndex: Int) {
        if (_uiState.value.result != null) return
        _uiState.update { it.copy(ordered = it.ordered - tokenIndex) }
    }

    fun type(text: String) {
        if (_uiState.value.result != null) return
        _uiState.update { it.copy(typed = text) }
    }

    /** Chấm câu sắp xếp / gõ chữ sau khi người học bấm "Kiểm tra". */
    fun check() {
        val s = _uiState.value
        when (val q = s.current) {
            is ExamQuestion.Order -> submit(ExamAnswer.Tokens(s.ordered.map { q.tokens[it] })) { it }
            is ExamQuestion.Type -> submit(ExamAnswer.Text(s.typed)) { it }
            else -> Unit
        }
    }

    private fun submit(answer: ExamAnswer, record: (ExamUiState) -> ExamUiState) {
        val s = _uiState.value
        val q = s.current ?: return
        if (s.result != null) return
        val ok = ExamGrader.isCorrect(q, answer)
        _uiState.value = record(s).copy(
            result = ok,
            correct = s.correct + if (ok) 1 else 0,
            wrong = if (ok) s.wrong else s.wrong + q,
            results = s.results + ok
        )
    }

    /** "Không nghe được lúc này": tắt câu nghe 15 phút, bỏ câu hiện tại và các câu nghe kế tiếp. */
    fun skipListening() {
        val s = _uiState.value
        if (s.current == null || s.result != null || !s.isListening) return
        ListeningPause.pause(clock.now())
        advance(s.copy(results = s.results + null))
    }

    fun next() = advance(_uiState.value)

    /** Sang câu sau; câu nghe gặp trên đường thì bỏ qua nếu đang tạm tắt. */
    private fun advance(from: ExamUiState) {
        // Đã xong lượt (kể cả khi bấm "Xem kết quả" hai lần liên tiếp): không chấm, không lưu thêm lần nữa.
        if (from.finished) return
        val s = skipPausedListening(from, from = from.index + 1)
        if (s.index < s.questions.size) {
            _uiState.value = s.copy(choice = null, bool = null, ordered = emptyList(), typed = "", result = null)
        } else {
            _uiState.value = s.copy(index = s.questions.size - 1, finished = true)
            if (s.graded == 0) return
            viewModelScope.launch {
                progressRepository.saveExam(
                    ExamResultEntity(
                        level = level,
                        setKey = setKey,
                        setTitle = s.title,
                        correct = s.correct,
                        total = s.graded,
                        takenAt = clock.now()
                    )
                )
                studyRepository.recordActivity(s.graded, s.correct)
            }
        }
    }

    /** Từ câu [from] trở đi, đánh dấu bỏ qua các câu nghe liền nhau khi người học đã tạm tắt câu nghe. */
    private fun skipPausedListening(state: ExamUiState, from: Int): ExamUiState {
        var i = from
        var results = state.results
        if (ListeningPause.isPaused(clock.now())) {
            while (i < state.questions.size && state.skills.getOrNull(i) == LISTEN_SKILL) {
                results = results + null
                i++
            }
        }
        return state.copy(index = i, results = results)
    }

    companion object {
        const val ROUND_SIZE = ExamRound.ROUND_SIZE
        const val LISTEN_SKILL = "nghe"
        /** Tên lưu vào lịch sử làm đề (dữ liệu, giống tên dạng đề trong JSON). */
        const val MIXED_TITLE = "Đề tổng hợp"
    }
}
