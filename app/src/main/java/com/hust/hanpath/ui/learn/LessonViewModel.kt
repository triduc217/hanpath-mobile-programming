package com.hust.hanpath.ui.learn

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hust.hanpath.data.repository.ContentRepository
import com.hust.hanpath.data.repository.ProgressRepository
import com.hust.hanpath.data.repository.StudyRepository
import com.hust.hanpath.data.repository.VocabularyRepository
import com.hust.hanpath.domain.model.ExampleSentence
import com.hust.hanpath.domain.model.Word
import com.hust.hanpath.domain.quiz.ChoiceQuestion
import com.hust.hanpath.domain.quiz.QuizGenerator
import com.hust.hanpath.domain.quiz.QuizScore
import com.hust.hanpath.ui.navigation.Routes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.hust.hanpath.domain.quiz.ListeningPause
import com.hust.hanpath.domain.quiz.QuestionKind
import com.hust.hanpath.ui.components.loadCatching

enum class LessonPhase { STUDY, QUIZ, RESULT }

data class LessonUiState(
    val level: Int,
    val index: Int,
    val isLoading: Boolean = true,
    /** Không đọc được dữ liệu bài: hiện lỗi có nút Thử lại (review 1.7). */
    val loadError: Boolean = false,
    val words: List<Word> = emptyList(),
    val phase: LessonPhase = LessonPhase.STUDY,
    val cardIndex: Int = 0,
    val examples: Map<String, List<ExampleSentence>> = emptyMap(),
    val questions: List<ChoiceQuestion> = emptyList(),
    val questionIndex: Int = 0,
    val picked: Int? = null,
    val correctCount: Int = 0,
    val addedToReview: Int = 0,
    /** Số câu nghe bỏ qua vì "Không nghe được lúc này"; không tính vào điểm. */
    val skipped: Int = 0
) {
    val currentWord: Word? get() = words.getOrNull(cardIndex)
    val currentQuestion: ChoiceQuestion? get() = questions.getOrNull(questionIndex)
    val score: QuizScore get() = QuizScore(correctCount, questions.size - skipped)
    val isEmpty: Boolean get() = !isLoading && !loadError && words.isEmpty()
    /** Đang làm bài kiểm tra và đã trả lời ít nhất một câu: thoát lúc này thì mất kết quả. */
    val hasUnsavedWork: Boolean get() = phase == LessonPhase.QUIZ && (questionIndex > 0 || picked != null)
    val answeredCount: Int get() = questionIndex + if (picked != null) 1 else 0
}

/**
 * Một bài từ vựng 15 từ: xem từng thẻ → làm bài trắc nghiệm nhanh → lưu tiến độ và đưa từ vào ôn tập.
 * Mọi thay đổi trạng thái đi qua _uiState.update { it.copy(...) } (Bài 7).
 */
class LessonViewModel(
    savedStateHandle: SavedStateHandle,
    private val vocabularyRepository: VocabularyRepository,
    private val studyRepository: StudyRepository,
    private val progressRepository: ProgressRepository,
    private val contentRepository: ContentRepository,
    private val quizGenerator: QuizGenerator = QuizGenerator()
) : ViewModel() {

    private val level: Int = checkNotNull(savedStateHandle[Routes.ARG_LEVEL])
    private val index: Int = checkNotNull(savedStateHandle[Routes.ARG_INDEX])

    private val _uiState = MutableStateFlow(LessonUiState(level, index))
    val uiState: StateFlow<LessonUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun retry() = load()

    private fun load() {
        _uiState.update { it.copy(isLoading = true, loadError = false) }
        viewModelScope.launch {
            loadCatching { vocabularyRepository.lessonWords(level, index) }
                .onSuccess { words ->
                    _uiState.update { it.copy(isLoading = false, words = words) }
                    words.firstOrNull()?.let { loadExamples(it) }
                }
                .onFailure { _uiState.update { it.copy(isLoading = false, loadError = true) } }
        }
    }

    private fun loadExamples(word: Word) {
        if (_uiState.value.examples.containsKey(word.id)) return
        viewModelScope.launch {
            val list = contentRepository.examples(word.id, limit = 2)
            _uiState.update { it.copy(examples = it.examples + (word.id to list)) }
        }
    }

    fun goToCard(i: Int) {
        val words = _uiState.value.words
        if (i !in words.indices) return
        _uiState.update { it.copy(cardIndex = i) }
        loadExamples(words[i])
    }

    fun startQuiz() {
        finishing = false
        viewModelScope.launch {
            val words = _uiState.value.words
            val pool = (words + vocabularyRepository.randomWords(level, 24)).map { it.toQuizWord() }
            val images = contentRepository.vocabImages()
            val questions = quizGenerator.lessonQuiz(words.map { it.toQuizWord() }, pool, hasImage = { it in images })
            _uiState.update {
                it.copy(phase = LessonPhase.QUIZ, questions = questions, questionIndex = 0, picked = null, correctCount = 0, skipped = 0)
            }
        }
    }

    /** "Không nghe được lúc này": tắt câu nghe 15 phút, bỏ câu này và các câu nghe sau, không tính điểm. */
    fun skipListening(nowMs: Long = System.currentTimeMillis()) {
        val state = _uiState.value
        val q = state.currentQuestion ?: return
        if (finishing || state.picked != null || q.kind != QuestionKind.LISTEN_TO_HANZI) return
        ListeningPause.pause(nowMs)
        _uiState.update { it.copy(skipped = it.skipped + 1) }
        nextQuestion()
    }

    fun pick(option: Int) {
        val state = _uiState.value
        val q = state.currentQuestion ?: return
        if (state.picked != null) return
        _uiState.update {
            it.copy(picked = option, correctCount = it.correctCount + if (q.isCorrect(option)) 1 else 0)
        }
    }

    /**
     * Đã sang câu cuối và đang lưu kết quả. Bấm "Câu tiếp" / "Xem kết quả" lần nữa trong lúc đó
     * từng làm bài bị lưu hai lần (tỉ lệ đúng ở Tiến độ vượt 100%), nên mọi thao tác sau đó bị bỏ qua.
     */
    private var finishing = false

    fun nextQuestion() {
        val state = _uiState.value
        if (finishing || state.phase != LessonPhase.QUIZ) return
        var i = state.questionIndex + 1
        var skipped = state.skipped
        if (ListeningPause.isPaused()) {
            while (i < state.questions.size && state.questions[i].kind == QuestionKind.LISTEN_TO_HANZI) { skipped++; i++ }
        }
        if (i < state.questions.size) {
            _uiState.update { it.copy(questionIndex = i, picked = null, skipped = skipped) }
        } else {
            _uiState.update { it.copy(skipped = skipped) }
            finish()
        }
    }

    private fun finish() {
        finishing = true
        viewModelScope.launch {
            val state = _uiState.value
            val added = studyRepository.learnWords(state.words.map { it.id })
            if (state.score.total > 0) progressRepository.completeLesson(level, index, state.score.ratio)
            studyRepository.recordActivity(state.score.total, state.correctCount)
            _uiState.update { it.copy(phase = LessonPhase.RESULT, addedToReview = added) }
        }
    }

    fun restart() {
        finishing = false
        _uiState.update { it.copy(phase = LessonPhase.STUDY, cardIndex = 0, picked = null, questionIndex = 0) }
    }
}
