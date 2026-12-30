package com.hust.hanpath.domain

import com.hust.hanpath.domain.exam.ExamAnswer
import com.hust.hanpath.domain.exam.ExamGrader
import com.hust.hanpath.domain.exam.ExamQuestion
import com.hust.hanpath.domain.quiz.QuestionKind
import com.hust.hanpath.domain.quiz.QuizGenerator
import com.hust.hanpath.domain.quiz.QuizScore
import com.hust.hanpath.domain.quiz.QuizWord
import com.hust.hanpath.domain.stroke.PathCommand
import com.hust.hanpath.domain.stroke.SvgPathParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class QuizStrokeExamTest {

    private val words = listOf(
        QuizWord("1", "你", "nǐ", "bạn"),
        QuizWord("2", "好", "hǎo", "tốt; khỏe"),
        QuizWord("3", "我", "wǒ", "tôi"),
        QuizWord("4", "是", "shì", "là"),
        QuizWord("5", "人", "rén", "người")
    )

    @Test
    fun question_hasFourDistinctOptionsIncludingAnswer() {
        val gen = QuizGenerator(Random(42))
        val q = gen.question(words[1], words, QuestionKind.HANZI_TO_MEANING)
        assertEquals(4, q.options.size)
        assertEquals(4, q.options.toSet().size)
        assertEquals("tốt", q.options[q.answer])
        assertTrue(q.isCorrect(q.answer))
        assertEquals("好", q.prompt)
    }

    @Test
    fun meaningToHanzi_answerIsHanzi() {
        val q = QuizGenerator(Random(1)).question(words[2], words, QuestionKind.MEANING_TO_HANZI)
        assertEquals("我", q.options[q.answer])
        assertEquals("tôi", q.prompt)
    }

    @Test
    fun lessonQuiz_oneQuestionPerWord() {
        val quiz = QuizGenerator(Random(7)).lessonQuiz(words)
        assertEquals(words.size, quiz.size)
        assertEquals(words.map { it.id }.toSet(), quiz.map { it.word.id }.toSet())
    }

    @Test
    fun lessonQuiz_usesPictureQuestionOnlyForWordsWithImages() {
        // 6 từ → hai câu ở vị trí "thấy nghĩa, chọn chữ"; chỉ từ có ảnh mới đổi thành câu nhìn ảnh.
        val six = words + QuizWord("6", "猫", "māo", "con mèo")
        val withImage = setOf("1", "2", "3", "4", "5", "6")
        val quiz = QuizGenerator(Random(3)).lessonQuiz(six, hasImage = { it in withImage })
        assertTrue(quiz.none { it.kind == QuestionKind.MEANING_TO_HANZI })
        assertEquals(2, quiz.count { it.kind == QuestionKind.PICTURE_TO_HANZI })
        // Câu nhìn ảnh vẫn chọn chữ Hán: đáp án là chữ của từ.
        quiz.filter { it.kind == QuestionKind.PICTURE_TO_HANZI }.forEach { q ->
            assertEquals(q.word.hanzi, q.options[q.answer])
        }
        val noImage = QuizGenerator(Random(3)).lessonQuiz(six)
        assertTrue(noImage.none { it.kind == QuestionKind.PICTURE_TO_HANZI })
    }

    @Test
    fun quizScore_ratio() {
        assertEquals(80, QuizScore(16, 20).percent)
        assertEquals(0.0, QuizScore(0, 0).ratio, 0.0)
    }

    @Test
    fun svgParser_flipsYAndReadsQuadratics() {
        val cmds = SvgPathParser.parse("M 350 571 Q 380 593 449 614 L 10 20 Z")
        assertEquals(PathCommand.MoveTo(350f, 329f), cmds[0])
        assertEquals(PathCommand.QuadTo(380f, 307f, 449f, 286f), cmds[1])
        assertEquals(PathCommand.LineTo(10f, 880f), cmds[2])
        assertEquals(PathCommand.Close, cmds[3])
    }

    @Test
    fun svgParser_relativeCommands() {
        val cmds = SvgPathParser.parse("m10 10 l5 5 5 -5", flip = false)
        assertEquals(PathCommand.MoveTo(10f, 10f), cmds[0])
        assertEquals(PathCommand.LineTo(15f, 15f), cmds[1])
        assertEquals(PathCommand.LineTo(20f, 10f), cmds[2])
    }

    @Test
    fun examGrader_allModes() {
        val mc = ExamQuestion.MultipleChoice("a", "p", "w", null, null, null, null, emptyList(), listOf("x", "y"), 1)
        assertTrue(ExamGrader.isCorrect(mc, ExamAnswer.Choice(1)))
        assertFalse(ExamGrader.isCorrect(mc, ExamAnswer.Choice(0)))

        val tf = ExamQuestion.TrueFalse("b", "p", "w", "你好", "你好", false)
        assertTrue(ExamGrader.isCorrect(tf, ExamAnswer.Bool(false)))

        val order = ExamQuestion.Order("c", "p", "w", listOf("我", "是", "学生"), "。", "我是学生")
        assertTrue(ExamGrader.isCorrect(order, ExamAnswer.Tokens(listOf("我", "是", "学生"))))
        assertFalse(ExamGrader.isCorrect(order, ExamAnswer.Tokens(listOf("是", "我", "学生"))))
        assertEquals("我是学生。", ExamGrader.correctText(order))

        val type = ExamQuestion.Type("d", "p", "w", "我是（nǐ）的朋友", "你")
        assertTrue(ExamGrader.isCorrect(type, ExamAnswer.Text(" 你 ")))
        assertFalse(ExamGrader.isCorrect(type, ExamAnswer.Text("")))
    }
}
