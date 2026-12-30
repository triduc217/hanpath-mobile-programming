package com.hust.hanpath.ui.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hust.hanpath.data.prefs.UserPreferencesRepository
import com.hust.hanpath.data.repository.StudyRepository
import com.hust.hanpath.data.repository.VocabularyRepository
import com.hust.hanpath.domain.model.Word
import com.hust.hanpath.domain.quiz.QuestionKind
import com.hust.hanpath.domain.quiz.QuizGenerator
import com.hust.hanpath.domain.srs.Grade
import com.hust.hanpath.domain.srs.Skill
import com.hust.hanpath.domain.srs.SrsCard
import com.hust.hanpath.domain.text.TextUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.hust.hanpath.domain.quiz.ListeningPause
import com.hust.hanpath.ui.components.loadCatching

/** Một thẻ trong phiên ôn: thẻ SRS + từ + (với kỹ năng Đọc/Nghe) 4 lựa chọn. */
data class ReviewItem(
    val card: SrsCard,
    val word: Word,
    val options: List<String> = emptyList(),
    val answer: Int = -1,
    val requeued: Boolean = false
) {
    val isMultipleChoice: Boolean get() = card.skill == Skill.READ || card.skill == Skill.LISTEN
}

data class ReviewUiState(
    val isLoading: Boolean = true,
    /** Không đọc được thẻ ôn: hiện lỗi có nút Thử lại (review 1.7). */
    val loadError: Boolean = false,
    val queue: List<ReviewItem> = emptyList(),
    val position: Int = 0,
    val picked: Int? = null,
    val revealed: Boolean = false,
    /** Câu nhận dạng giọng nói trả về (kỹ năng Nói). */
    val heard: String? = null,
    val reviewed: Int = 0,
    val correct: Int = 0
) {
    val current: ReviewItem? get() = queue.getOrNull(position)
    val finished: Boolean get() = !isLoading && !loadError && position >= queue.size
    val isEmpty: Boolean get() = !isLoading && !loadError && queue.isEmpty()
    val answeredCorrectly: Boolean? get() = current?.let { item -> picked?.let { it == item.answer } }
    /** Nghe được có chứa đúng chữ Hán không. */
    val heardMatches: Boolean? get() = heard?.let { h -> current?.word?.hanzi?.let { TextUtils.normalizeAnswer(h).contains(TextUtils.normalizeAnswer(it)) } }
}

/**
 * Phiên ôn tập lặp lại ngắt quãng 4 kỹ năng.
 * Đọc: thấy chữ, chọn nghĩa · Nghe: nghe, chọn chữ · Viết: thấy nghĩa, tự viết · Nói: thấy chữ, đọc to.
 */
class ReviewViewModel(
    private val studyRepository: StudyRepository,
    private val vocabularyRepository: VocabularyRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val quizGenerator: QuizGenerator = QuizGenerator()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReviewUiState())
    val uiState: StateFlow<ReviewUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        _uiState.value = ReviewUiState(isLoading = true)
        viewModelScope.launch {
            loadCatching { buildQueue() }
                .onSuccess { items ->
                    // Câu nghe đang tạm tắt ("Không nghe được lúc này"): thẻ nghe để lần sau, vẫn đến hạn.
                    val queue = if (ListeningPause.isPaused()) items.filter { it.card.skill != Skill.LISTEN } else items
                    _uiState.value = ReviewUiState(isLoading = false, queue = queue)
                }
                .onFailure { _uiState.value = ReviewUiState(isLoading = false, loadError = true) }
        }
    }

    private suspend fun buildQueue(): List<ReviewItem> {
        val skills = preferencesRepository.current().reviewSkills
        val cards = studyRepository.dueCards(skills, SESSION_SIZE)
        val words = vocabularyRepository.getWords(cards.map { it.wordId }.distinct()).associateBy { it.id }
        // Lựa chọn nhiễu lấy cùng cấp với từ đang ôn để câu hỏi không quá dễ.
        val pool = (words.values + words.values.map { it.level }.distinct()
            .flatMap { vocabularyRepository.randomWords(it, 12) })
            .map { it.toQuizWord() }
        val items = cards.mapNotNull { card ->
            val word = words[card.wordId] ?: return@mapNotNull null
            when (card.skill) {
                Skill.READ -> quizGenerator.question(word.toQuizWord(), pool, QuestionKind.HANZI_TO_MEANING)
                    .let { ReviewItem(card, word, it.options, it.answer) }
                Skill.LISTEN -> quizGenerator.question(word.toQuizWord(), pool, QuestionKind.LISTEN_TO_HANZI)
                    .let { ReviewItem(card, word, it.options, it.answer) }
                else -> ReviewItem(card, word)
            }
        }
        return items
    }

    /** "Không nghe được lúc này": tắt câu nghe 15 phút; các thẻ nghe còn lại trong phiên để lần sau, không chấm. */
    fun skipListening(nowMs: Long = System.currentTimeMillis()) {
        val s = _uiState.value
        val item = s.current ?: return
        if (item.card.skill != Skill.LISTEN || s.picked != null) return
        ListeningPause.pause(nowMs)
        val rest = s.queue.drop(s.position).filter { it.card.skill != Skill.LISTEN }
        _uiState.value = s.copy(queue = s.queue.take(s.position) + rest, picked = null, revealed = false, heard = null)
    }

    fun pick(option: Int) {
        if (_uiState.value.picked != null) return
        _uiState.update { it.copy(picked = option, revealed = true) }
    }

    fun reveal() {
        _uiState.update { it.copy(revealed = true) }
    }

    fun onHeard(text: String?) {
        _uiState.update { it.copy(heard = text.orEmpty(), revealed = true) }
    }

    /** Chấm thẻ hiện tại và sang thẻ sau. Sai thì thẻ được đưa xuống cuối phiên một lần nữa. */
    fun grade(grade: Grade) {
        val state = _uiState.value
        val item = state.current ?: return
        viewModelScope.launch {
            val updated = studyRepository.grade(item.card, grade)
            _uiState.update { s ->
                val requeue = grade == Grade.AGAIN && !item.requeued
                s.copy(
                    queue = if (requeue) s.queue + item.copy(card = updated, requeued = true) else s.queue,
                    position = s.position + 1,
                    picked = null,
                    revealed = false,
                    heard = null,
                    reviewed = s.reviewed + 1,
                    correct = s.correct + if (grade == Grade.AGAIN) 0 else 1
                )
            }
        }
    }

    companion object {
        const val SESSION_SIZE = 30
    }
}
