package com.hust.hanpath.ui.learn

import com.hust.hanpath.ui.components.loadCatching
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hust.hanpath.data.content.AnswerKeyDto
import com.hust.hanpath.data.content.GrammarSlideDto
import com.hust.hanpath.data.content.UnitDto
import com.hust.hanpath.data.local.UnitProgressEntity
import com.hust.hanpath.data.repository.ContentRepository
import com.hust.hanpath.data.repository.ProgressRepository
import com.hust.hanpath.data.repository.StudyRepository
import com.hust.hanpath.data.repository.VocabularyRepository
import com.hust.hanpath.domain.curriculum.Curriculum
import com.hust.hanpath.domain.curriculum.UnitInfo
import com.hust.hanpath.domain.curriculum.UnitStep
import com.hust.hanpath.domain.model.Word
import com.hust.hanpath.domain.quiz.QuestionKind
import com.hust.hanpath.domain.quiz.QuizGenerator
import com.hust.hanpath.domain.quiz.QuizScore
import com.hust.hanpath.ui.navigation.Routes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

/** Câu hỏi của bài kiểm tra chặng: gộp câu tự kiểm tra ngữ pháp và câu từ vựng về một dạng. */
data class TestQuestion(
    val prompt: String,
    val promptIsHanzi: Boolean,
    val options: List<String>,
    val optionsAreHanzi: Boolean,
    val answer: Int,
    val explain: String
)

data class UnitTestState(
    val questions: List<TestQuestion> = emptyList(),
    val index: Int = 0,
    val picked: Int? = null,
    val correct: Int = 0,
    val finished: Boolean = false
) {
    val current: TestQuestion? get() = questions.getOrNull(index)
    val score: QuizScore get() = QuizScore(correct, questions.size)
}

private data class UnitContent(
    val unit: UnitDto? = null,
    val slides: List<GrammarSlideDto> = emptyList(),
    val answers: Map<Int, AnswerKeyDto> = emptyMap(),
    val words: List<Word> = emptyList(),
    val loaded: Boolean = false,
    val failed: Boolean = false
)

data class UnitUiState(
    val unit: Int,
    val info: UnitInfo?,
    val isLoading: Boolean = true,
    val loadError: Boolean = false,
    val content: UnitDto? = null,
    val slides: List<GrammarSlideDto> = emptyList(),
    val answers: Map<Int, AnswerKeyDto> = emptyMap(),
    val words: List<Word> = emptyList(),
    val progress: UnitProgressEntity = UnitProgressEntity(unit = unit),
    val step: UnitStep = UnitStep.VOCAB,
    val slideIndex: Int = 0,
    val test: UnitTestState = UnitTestState()
) {
    val isPassed: Boolean get() = Curriculum.isPassed(progress.bestScore)
    val hasNextUnit: Boolean get() = unit < Curriculum.UNITS.last()
}

/** Bài giáo trình 4 bước: Từ mới → Ngữ pháp → Luyện tập → Kiểm tra (đạt 80% mở bài sau). */
class UnitViewModel(
    savedStateHandle: SavedStateHandle,
    private val contentRepository: ContentRepository,
    private val vocabularyRepository: VocabularyRepository,
    private val studyRepository: StudyRepository,
    private val progressRepository: ProgressRepository,
    private val random: Random = Random.Default
) : ViewModel() {

    val unit: Int = checkNotNull(savedStateHandle[Routes.ARG_UNIT])

    private val content = MutableStateFlow(UnitContent())
    private val step = MutableStateFlow(UnitStep.VOCAB)
    private val slideIndex = MutableStateFlow(0)
    private val test = MutableStateFlow(UnitTestState())

    val uiState: StateFlow<UnitUiState> = combine(
        content, progressRepository.units(), step, slideIndex, test
    ) { c, units, s, slide, t ->
        UnitUiState(
            unit = unit,
            info = Curriculum.UNIT_INFO[unit],
            isLoading = !c.loaded && !c.failed,
            loadError = c.failed,
            content = c.unit,
            slides = c.slides,
            answers = c.answers,
            words = c.words,
            progress = units[unit] ?: UnitProgressEntity(unit = unit),
            step = s,
            slideIndex = slide,
            test = t
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UnitUiState(unit, Curriculum.UNIT_INFO[unit]))

    init {
        load()
    }

    /** Đọc nội dung bài; lỗi thì màn hình hiện nút Thử lại (review 1.7). */
    fun retry() = load()

    private fun load() {
        content.value = UnitContent()
        viewModelScope.launch {
            content.value = loadCatching {
                UnitContent(
                    unit = contentRepository.unit(unit),
                    slides = contentRepository.grammarSlides(unit),
                    answers = contentRepository.answerKeys(unit),
                    words = vocabularyRepository.unitWords(unit),
                    loaded = true
                )
            }.getOrElse { UnitContent(failed = true) }
        }
    }

    fun selectStep(s: UnitStep) {
        step.value = s
        if (s == UnitStep.TEST && test.value.questions.isEmpty()) newTest()
    }

    fun goToSlide(i: Int) {
        if (i in content.value.slides.indices) slideIndex.value = i
    }

    /** Bước 1 xong: đưa toàn bộ từ của bài vào ôn tập. */
    fun completeVocab() {
        viewModelScope.launch {
            studyRepository.learnWords(content.value.words.map { it.id })
            progressRepository.updateUnit(unit) { it.copy(vocabDone = true) }
            step.value = UnitStep.GRAMMAR
        }
    }

    fun completeGrammar() {
        viewModelScope.launch {
            progressRepository.updateUnit(unit) { it.copy(grammarDone = true) }
            step.value = UnitStep.PRACTICE
        }
    }

    fun completePractice() {
        viewModelScope.launch {
            progressRepository.updateUnit(unit) { it.copy(practiceDone = true) }
            selectStep(UnitStep.TEST)
        }
    }

    /** Ghép tối đa 10 câu tự kiểm tra ngữ pháp và phần còn lại là câu từ vựng, tổng 20 câu. */
    fun newTest() {
        val c = content.value
        val grammarQs = c.slides.flatMap { it.check }.shuffled(random).take(10).map {
            TestQuestion(it.q, false, it.opts, true, it.a, it.why)
        }
        val generator = QuizGenerator(random)
        val pool = c.words.map { it.toQuizWord() }
        val vocabQs = c.words.shuffled(random)
            .take(Curriculum.TEST_SIZE - grammarQs.size)
            .mapIndexed { i, w ->
                val kind = if (i % 2 == 0) QuestionKind.HANZI_TO_MEANING else QuestionKind.MEANING_TO_HANZI
                val q = generator.question(w.toQuizWord(), pool, kind)
                TestQuestion(
                    prompt = q.prompt,
                    promptIsHanzi = kind == QuestionKind.HANZI_TO_MEANING,
                    options = q.options,
                    optionsAreHanzi = kind == QuestionKind.MEANING_TO_HANZI,
                    answer = q.answer,
                    explain = q.explain
                )
            }
        test.value = UnitTestState(questions = (grammarQs + vocabQs).shuffled(random))
    }

    fun pickAnswer(option: Int) {
        val t = test.value
        val q = t.current ?: return
        if (t.picked != null) return
        test.value = t.copy(picked = option, correct = t.correct + if (option == q.answer) 1 else 0)
    }

    fun nextTestQuestion() {
        val t = test.value
        if (t.index + 1 < t.questions.size) {
            test.value = t.copy(index = t.index + 1, picked = null)
        } else {
            test.update { it.copy(finished = true) }
            viewModelScope.launch {
                progressRepository.recordUnitTest(unit, t.score.ratio)
                studyRepository.recordActivity(t.questions.size, t.correct)
            }
        }
    }
}
