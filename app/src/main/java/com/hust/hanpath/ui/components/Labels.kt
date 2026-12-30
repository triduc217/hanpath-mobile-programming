package com.hust.hanpath.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import com.hust.hanpath.R
import com.hust.hanpath.data.prefs.ThemeMode
import com.hust.hanpath.domain.curriculum.UnitStep
import com.hust.hanpath.domain.exam.ExamQuestion
import com.hust.hanpath.domain.exam.ExamGrader
import com.hust.hanpath.domain.srs.Grade
import com.hust.hanpath.domain.srs.Skill
import com.hust.hanpath.domain.stats.StudyStats

/*
 * Tầng domain chỉ giữ mã (enum, số); chữ hiện lên màn hình lấy từ strings.xml ở đây.
 * Muốn dịch app sang ngôn ngữ khác chỉ cần thêm thư mục values-xx, không phải sửa code.
 */

@StringRes
fun Skill.labelRes(): Int = when (this) {
    Skill.READ -> R.string.skill_read
    Skill.LISTEN -> R.string.skill_listen
    Skill.WRITE -> R.string.skill_write
    Skill.SPEAK -> R.string.skill_speak
}

@StringRes
fun Grade.labelRes(): Int = when (this) {
    Grade.AGAIN -> R.string.grade_again
    Grade.HARD -> R.string.grade_hard
    Grade.GOOD -> R.string.grade_good
    Grade.EASY -> R.string.grade_easy
}

@StringRes
fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.theme_system
    ThemeMode.LIGHT -> R.string.theme_light
    ThemeMode.DARK -> R.string.theme_dark
}

@StringRes
fun UnitStep.labelRes(): Int = when (this) {
    UnitStep.VOCAB -> R.string.step_vocab
    UnitStep.GRAMMAR -> R.string.step_grammar
    UnitStep.PRACTICE -> R.string.step_practice
    UnitStep.TEST -> R.string.step_test
}

@StringRes
fun UnitStep.hintRes(): Int = when (this) {
    UnitStep.VOCAB -> R.string.step_vocab_hint
    UnitStep.GRAMMAR -> R.string.step_grammar_hint
    UnitStep.PRACTICE -> R.string.step_practice_hint
    UnitStep.TEST -> R.string.step_test_hint
}

/** Kỹ năng của một dạng đề luyện (khoá "nghe", "doc", "viet" trong dữ liệu). */
@StringRes
fun examSkillRes(skill: String): Int = when (skill) {
    "nghe" -> R.string.skill_listen
    "doc" -> R.string.skill_read
    "viet" -> R.string.skill_write
    else -> R.string.exam_skill_mixed
}

/** "HSK 3", riêng cấp 7 là "HSK 7–9". */
@Composable
fun levelName(level: Int): String =
    if (level == 7) stringResource(R.string.level_name_7_9) else stringResource(R.string.level_name, level)

/** "T2" … "CN" cho một chỉ số ngày. */
@Composable
fun weekdayName(day: Long): String = stringArrayResource(R.array.weekdays_short)[StudyStats.dayOfWeek(day)]

/** Đề bài: lấy từ dữ liệu, nếu dữ liệu không ghi thì dùng câu mặc định theo dạng câu hỏi. */
@Composable
fun ExamQuestion.promptText(): String = when (prompt) {
    // Dữ liệu ghi "Nghe và chọn … bạn nghe được": đứng dưới nhãn "Phần Nghe" và nút "Phát lại"
    // thì chữ "Nghe" lặp năm lần (review 1.7). Viết gọn lại, nghĩa giữ nguyên.
    PROMPT_LISTEN_WORD -> stringResource(R.string.exam_prompt_chon_tu_vua_doc)
    PROMPT_LISTEN_SENTENCE -> stringResource(R.string.exam_prompt_chon_cau_vua_doc)
    else -> promptOrDefault()
}

private const val PROMPT_LISTEN_WORD = "Nghe và chọn từ bạn nghe được"
private const val PROMPT_LISTEN_SENTENCE = "Nghe và chọn câu bạn nghe được"

@Composable
private fun ExamQuestion.promptOrDefault(): String = prompt.ifBlank {
    stringResource(
        when (this) {
            is ExamQuestion.MultipleChoice -> R.string.exam_prompt_choice
            is ExamQuestion.TrueFalse -> R.string.exam_prompt_true_false
            is ExamQuestion.Order -> R.string.exam_prompt_order
            is ExamQuestion.Type -> R.string.exam_prompt_type
        }
    )
}

/**
 * Đáp án đúng viết thành chữ. Câu đúng/sai dùng đúng nhãn của hai nút trả lời
 * ("Giống câu nghe" / "Khác câu nghe") để lời chấm khớp với cái người học vừa bấm.
 */
@Composable
fun correctAnswerText(q: ExamQuestion): String =
    if (q is ExamQuestion.TrueFalse) stringResource(if (q.answer) R.string.exam_giong_cau_nghe else R.string.exam_khac_cau_nghe)
    else ExamGrader.correctText(q)

/**
 * Hình dán cho chủ đề từng bài giáo trình (nội dung, không phải icon điều hướng).
 * Thứ tự khớp Curriculum.UNIT_INFO: 1 chào hỏi … 9 nhà cửa.
 */
@DrawableRes
fun unitSticker(unit: Int): Int = when (unit) {
    1 -> R.drawable.st_hello
    2 -> R.drawable.st_clock
    3 -> R.drawable.st_shopping
    4 -> R.drawable.st_palette
    5 -> R.drawable.st_signpost
    6 -> R.drawable.st_weather
    7 -> R.drawable.st_bowl
    8 -> R.drawable.st_suitcase
    9 -> R.drawable.st_house
    else -> R.drawable.st_book
}

/** Hình dán cho kỹ năng ôn tập. */
@DrawableRes
fun skillSticker(skill: Skill): Int = when (skill) {
    Skill.READ -> R.drawable.st_read
    Skill.LISTEN -> R.drawable.st_listen
    Skill.WRITE -> R.drawable.st_write
    Skill.SPEAK -> R.drawable.st_speak
}

/** Hình dán cho phần thi theo khoá kỹ năng trong dữ liệu đề (nghe / doc / viet). */
@DrawableRes
fun examSkillSticker(skill: String): Int = when (skill) {
    "nghe" -> R.drawable.st_listen
    "doc" -> R.drawable.st_read
    "viet" -> R.drawable.st_write
    else -> R.drawable.st_exam
}

/**
 * Tên ngắn của dạng đề khi đã nằm dưới tiêu đề phần thi (Nghe / Đọc / Viết):
 * bỏ chữ "Nghe…", "Đọc…" lặp lại ở mọi dòng. Dạng đề mới chưa có tên ngắn thì dùng tên trong dữ liệu.
 */
@Composable
fun examSetShortTitle(key: String, fallback: String): String = when (key) {
    "nghe-tu" -> stringResource(R.string.set_nghe_tu)
    "nghe-dungsai" -> stringResource(R.string.set_nghe_dungsai)
    "nghe-chon-cau" -> stringResource(R.string.set_nghe_chon_cau)
    "nghe-hoi-thoai" -> stringResource(R.string.set_nghe_hoi_thoai)
    "doc-dien-tu" -> stringResource(R.string.set_doc_dien_tu)
    "doc-hoi-dap" -> stringResource(R.string.set_doc_hoi_dap)
    "doc-doan-van" -> stringResource(R.string.set_doc_doan_van)
    "viet-sap-xep" -> stringResource(R.string.set_viet_sap_xep)
    "viet-pinyin" -> stringResource(R.string.set_viet_pinyin)
    "viet-bo-phan" -> stringResource(R.string.set_viet_bo_phan)
    else -> fallback
}

/**
 * Vị trí màu pastel (0 tím, 1 xanh ngọc, 2 đào, 3 san hô, 4 lime) làm nền tròn sau một hình dán (bản 1.6).
 * Gán theo ý nghĩa để cùng một hình luôn cùng màu ở mọi màn: nghe = tím, đọc = xanh, viết = đào, nói = san hô.
 */
fun stickerTintIndex(@DrawableRes res: Int): Int = when (res) {
    R.drawable.st_listen, R.drawable.st_answers, R.drawable.st_words, R.drawable.st_exam, R.drawable.st_moon -> 0
    R.drawable.st_read, R.drawable.st_accuracy, R.drawable.st_book, R.drawable.st_gear, R.drawable.st_hello -> 1
    R.drawable.st_write, R.drawable.st_due, R.drawable.st_trophy, R.drawable.st_palette, R.drawable.st_bell, R.drawable.st_suitcase -> 2
    R.drawable.st_speak, R.drawable.st_streak, R.drawable.st_lantern, R.drawable.st_shopping, R.drawable.st_house -> 3
    R.drawable.st_reviewed, R.drawable.st_goal, R.drawable.st_clock, R.drawable.st_weather -> 4
    else -> 0
}
