package com.hust.hanpath.ui

import androidx.lifecycle.SavedStateHandle
import com.hust.hanpath.domain.exam.ExamQuestion
import com.hust.hanpath.domain.quiz.QuizGenerator
import com.hust.hanpath.domain.quiz.ListeningPause
import com.hust.hanpath.domain.quiz.QuestionKind
import org.junit.Assert.assertFalse
import com.hust.hanpath.ui.learn.LessonPhase
import com.hust.hanpath.ui.learn.LessonViewModel
import com.hust.hanpath.ui.navigation.Routes
import com.hust.hanpath.ui.practice.ExamViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.random.Random

/**
 * Kiểm thử ViewModel trên JVM (thư mục src/test): thay Dispatchers.Main bằng dispatcher test,
 * truyền repository giả, rồi kiểm tra UiState sau mỗi sự kiện.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelTest {

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        ListeningPause.resume()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        ListeningPause.resume()
    }

    @Test
    fun lesson_answerAllCorrect_addsWordsToReviewAndSavesProgress() {
        // Arrange
        val study = FakeStudyRepository()
        val progress = FakeProgressRepository()
        val vm = LessonViewModel(
            SavedStateHandle(mapOf(Routes.ARG_LEVEL to 1, Routes.ARG_INDEX to 0)),
            FakeVocabularyRepository(), study, progress, FakeContentRepository(), QuizGenerator(Random(3))
        )
        assertEquals(5, vm.uiState.value.words.size)
        assertEquals(LessonPhase.STUDY, vm.uiState.value.phase)

        // Act: làm bài, chọn đúng mọi câu
        vm.startQuiz()
        assertEquals(LessonPhase.QUIZ, vm.uiState.value.phase)
        repeat(vm.uiState.value.questions.size) {
            val q = vm.uiState.value.currentQuestion!!
            vm.pick(q.answer)
            vm.nextQuestion()
        }

        // Assert
        val state = vm.uiState.value
        assertEquals(LessonPhase.RESULT, state.phase)
        assertEquals(5, state.score.correct)
        assertEquals(5, state.addedToReview)
        assertEquals(sampleWords.map { it.id }, study.learned)
        assertEquals(1.0, progress.lessons.value.single().quizScore, 1e-9)
    }

    @Test
    fun lesson_pickTwice_countsOnlyFirstAnswer() {
        val vm = LessonViewModel(
            SavedStateHandle(mapOf(Routes.ARG_LEVEL to 1, Routes.ARG_INDEX to 0)),
            FakeVocabularyRepository(), FakeStudyRepository(), FakeProgressRepository(),
            FakeContentRepository(), QuizGenerator(Random(5))
        )
        vm.startQuiz()
        val q = vm.uiState.value.currentQuestion!!
        vm.pick((q.answer + 1) % q.options.size) // chọn sai
        vm.pick(q.answer) // chọn lại: bị bỏ qua
        assertEquals(0, vm.uiState.value.correctCount)
    }

    @Test
    fun exam_gradesEachModeAndSavesResult() {
        val questions = listOf(
            ExamQuestion.MultipleChoice("q1", "p", "", null, "我（ ）学生", null, null, emptyList(), listOf("是", "有"), 0),
            ExamQuestion.TrueFalse("q2", "p", "", "你好", "你好", true),
            ExamQuestion.Order("q3", "p", "", listOf("我", "是", "学生"), "。", "我是学生"),
            ExamQuestion.Type("q4", "p", "", "（nǐ）好", "你")
        )
        val progress = FakeProgressRepository()
        val vm = ExamViewModel(
            SavedStateHandle(mapOf(Routes.ARG_LEVEL to 1, Routes.ARG_SET_KEY to "doc")),
            FakeContentRepository(questions), progress, FakeStudyRepository(), Random(1)
        )
        assertEquals(4, vm.uiState.value.questions.size)

        repeat(4) {
            when (val q = vm.uiState.value.current!!) {
                is ExamQuestion.MultipleChoice -> vm.choose(q.answer)
                is ExamQuestion.TrueFalse -> vm.answerTrueFalse(!q.answer) // cố ý sai 1 câu
                is ExamQuestion.Order -> {
                    q.tokens.indices.forEach { vm.addToken(it) }
                    assertTrue(vm.uiState.value.canCheck)
                    vm.check()
                }
                is ExamQuestion.Type -> {
                    vm.type("你")
                    vm.check()
                }
            }
            vm.next()
        }

        val state = vm.uiState.value
        assertTrue(state.finished)
        assertEquals(3, state.correct)
        assertEquals(1, state.wrong.size)
        assertEquals(3, progress.exams.single().correct)
    }

    @Test
    fun exam_unsavedWorkOnlyAfterFirstAnswer() {
        val questions = listOf(
            ExamQuestion.TrueFalse("q1", "p", "", "你好", "你好", true),
            ExamQuestion.TrueFalse("q2", "p", "", "你好", "再见", false)
        )
        val vm = ExamViewModel(
            SavedStateHandle(mapOf(Routes.ARG_LEVEL to 1, Routes.ARG_SET_KEY to "doc")),
            FakeContentRepository(questions), FakeProgressRepository(), FakeStudyRepository(), Random(1)
        )
        assertFalse(vm.uiState.value.hasUnsavedWork)
        vm.answerTrueFalse(true)
        assertTrue(vm.uiState.value.hasUnsavedWork)
        vm.next()
        vm.answerTrueFalse(false)
        vm.next()
        assertTrue(vm.uiState.value.finished)
        assertFalse(vm.uiState.value.hasUnsavedWork)
    }

    @Test
    fun exam_skipListening_skipsRestWithoutScoringOrSaving() {
        val questions = List(3) { i -> ExamQuestion.TrueFalse("n$i", "p", "", "你好", "你好", true) }
        val progress = FakeProgressRepository()
        val vm = ExamViewModel(
            SavedStateHandle(mapOf(Routes.ARG_LEVEL to 1, Routes.ARG_SET_KEY to "nghe")),
            FakeContentRepository(questions, skill = "nghe"), progress, FakeStudyRepository(), Random(1)
        )
        assertTrue(vm.uiState.value.isListening)
        vm.skipListening()

        val state = vm.uiState.value
        assertTrue(state.finished)
        assertEquals(3, state.skipped)
        assertEquals(0, state.graded)
        assertTrue(progress.exams.isEmpty())
        assertTrue(ListeningPause.isPaused())
    }

    @Test
    fun lesson_skipListening_notCountedInScore() {
        val vm = LessonViewModel(
            SavedStateHandle(mapOf(Routes.ARG_LEVEL to 1, Routes.ARG_INDEX to 0)),
            FakeVocabularyRepository(), FakeStudyRepository(), FakeProgressRepository(),
            FakeContentRepository(), QuizGenerator(Random(3))
        )
        vm.startQuiz()
        val listening = vm.uiState.value.questions.count { it.kind == QuestionKind.LISTEN_TO_HANZI }
        assertTrue(listening > 0)
        while (vm.uiState.value.phase == LessonPhase.QUIZ) {
            val q = vm.uiState.value.currentQuestion!!
            if (q.kind == QuestionKind.LISTEN_TO_HANZI) {
                vm.skipListening()
            } else {
                vm.pick(q.answer)
                vm.nextQuestion()
            }
        }
        val state = vm.uiState.value
        assertEquals(listening, state.skipped)
        assertEquals(state.questions.size - listening, state.score.total)
        assertEquals(state.score.total, state.score.correct)
    }

    @Test
    fun listeningPause_lastsFifteenMinutes() {
        ListeningPause.pause(nowMs = 1_000L)
        assertTrue(ListeningPause.isPaused(1_000L + 14 * 60_000L))
        assertFalse(ListeningPause.isPaused(1_000L + 15 * 60_000L))
    }

    @Test
    fun lesson_doubleTapOnLastQuestion_recordsOnce() {
        val study = FakeStudyRepository()
        val vm = LessonViewModel(
            SavedStateHandle(mapOf(Routes.ARG_LEVEL to 1, Routes.ARG_INDEX to 0)),
            FakeVocabularyRepository(), study, FakeProgressRepository(),
            FakeContentRepository(), QuizGenerator(Random(3))
        )
        vm.startQuiz()
        val total = vm.uiState.value.questions.size
        repeat(total) {
            vm.pick(vm.uiState.value.currentQuestion!!.answer)
            vm.nextQuestion()
        }
        vm.nextQuestion() // bấm thêm lần nữa ở màn kết quả / câu cuối
        assertEquals(total to total, study.activity)
    }

    @Test
    fun exam_doubleTapOnResult_savesOnce() {
        val progress = FakeProgressRepository()
        val vm = ExamViewModel(
            SavedStateHandle(mapOf(Routes.ARG_LEVEL to 1, Routes.ARG_SET_KEY to "doc")),
            FakeContentRepository(listOf(ExamQuestion.TrueFalse("q1", "p", "", "你好", "你好", true))),
            progress, FakeStudyRepository(), Random(1)
        )
        vm.answerTrueFalse(true)
        vm.next()
        vm.next()
        assertEquals(1, progress.exams.size)
    }
}
