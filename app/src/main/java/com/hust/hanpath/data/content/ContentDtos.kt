package com.hust.hanpath.data.content

import com.squareup.moshi.JsonClass

/*
 * Lớp dữ liệu (DTO) khớp với các file JSON trong assets/data (lấy từ bản web HanPath).
 * Moshi sinh adapter lúc biên dịch nhờ KSP: @JsonClass(generateAdapter = true) (Bài 8).
 * Trường nào có thể thiếu trong file thì có giá trị mặc định hoặc kiểu nullable.
 */

// ---------- Từ vựng theo cấp: hsk1.json … hsk7.json ----------
@JsonClass(generateAdapter = true)
data class LevelFileDto(
    val level: Int,
    val words: List<WordDto>,
    val grammar: List<GrammarDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class WordDto(
    val id: String,
    val h: String,
    val t: String? = null,
    val p: String,
    val m: String = "",
    val pos: List<String> = emptyList(),
    val vi: String? = null,
    val chars: List<CharDto>? = null
)

@JsonClass(generateAdapter = true)
data class CharDto(
    val c: String,
    val r: String? = null,
    val d: String? = null,
    val e: String? = null
)

@JsonClass(generateAdapter = true)
data class GrammarDto(
    val cat: String = "",
    val detail: String = "",
    val content: String = ""
)

/** Bảng dịch đề cương ngữ pháp sang tiếng Việt (grammar-vi.json của bản web). */
@JsonClass(generateAdapter = true)
data class GrammarViDto(
    val cat: Map<String, String> = emptyMap(),
    val detail: Map<String, String> = emptyMap(),
    val content: Map<String, String> = emptyMap()
)

// ---------- Câu ví dụ: sentencesN.json = { wordId: [câu] } ----------
@JsonClass(generateAdapter = true)
data class SentenceDto(
    val hz: String,
    val py: String = "",
    val g: List<GlossDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GlossDto(val w: String, val vi: String = "")

// ---------- Bài đọc: readings.json ----------
@JsonClass(generateAdapter = true)
data class ReadingDto(
    val id: String,
    val level: Int,
    val title: TitleDto,
    val chars: Int = 0,
    val sents: List<ReadingSentDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TitleDto(val hz: String, val py: String = "")

@JsonClass(generateAdapter = true)
data class ReadingSentDto(
    val hz: String,
    val g: List<GlossDto> = emptyList(),
    val w: List<ReadingWordDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ReadingWordDto(val hz: String, val py: String = "", val vi: String = "")

// ---------- Giáo trình 9 bài: giaotrinh.json ----------
@JsonClass(generateAdapter = true)
data class UnitDto(
    val n: Int,
    val title: String,
    val words: List<UnitWordDto> = emptyList(),
    val grammar: List<UnitGrammarDto> = emptyList(),
    val exercises: List<UnitExerciseDto> = emptyList(),
    val gloss: Map<String, UnitGlossDto>? = null
)

@JsonClass(generateAdapter = true)
data class UnitWordDto(
    val stt: Int,
    val h: String,
    val p: String,
    val loai: String = "",
    val vi: String = ""
)

@JsonClass(generateAdapter = true)
data class UnitGrammarDto(
    val no: Int,
    val title: String,
    val cautruc: List<String> = emptyList(),
    val dich: String? = null,
    val cachdung: List<String> = emptyList(),
    val examples: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class UnitExerciseDto(
    val no: Int,
    val kind: String,
    val title: String,
    val topic: String? = null,
    val hint: String? = null,
    val items: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class UnitGlossDto(val py: String = "", val vi: String = "")

// ---------- Bài giảng ngữ pháp dạng slide: giang.json = { "1": [slide] } ----------
@JsonClass(generateAdapter = true)
data class GrammarSlideDto(
    val key: String,
    val title: String,
    val sub: String = "",
    val hook: HookDto? = null,
    val formulas: List<String> = emptyList(),
    val explain: List<String> = emptyList(),
    val rules: List<String> = emptyList(),
    val compare: CompareDto? = null,
    val mistakes: List<MistakeDto> = emptyList(),
    val examples: List<ExampleDto> = emptyList(),
    val check: List<CheckDto> = emptyList(),
    val recap: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class HookDto(val vi: String = "", val hz: String = "", val py: String = "")

@JsonClass(generateAdapter = true)
data class CompareDto(val vi: String = "", val zh: String = "", val py: String = "", val note: String = "")

@JsonClass(generateAdapter = true)
data class MistakeDto(val sai: String, val dung: String, val why: String = "")

@JsonClass(generateAdapter = true)
data class ExampleDto(val hz: String, val py: String = "", val vi: String = "")

@JsonClass(generateAdapter = true)
data class CheckDto(val q: String, val opts: List<String>, val a: Int, val why: String = "")

// ---------- Đáp án mẫu: dapan.json = { unit: { bài: {q, a, note, tips} } } ----------
@JsonClass(generateAdapter = true)
data class AnswerKeyDto(
    val note: String? = null,
    val q: List<String> = emptyList(),
    val a: List<String?> = emptyList(),
    val tips: List<String>? = null
)

// ---------- Từ của từng bài giáo trình: unitwords.json ----------
@JsonClass(generateAdapter = true)
data class UnitWordsDto(val words: List<WordDto> = emptyList())

// ---------- Luyện đề: luyende.json (mục lục) và luyende-N.json ----------
@JsonClass(generateAdapter = true)
data class ExamIndexDto(val levels: Map<String, List<ExamSetDto>> = emptyMap())

@JsonClass(generateAdapter = true)
data class ExamSetDto(
    val key: String,
    val skill: String = "",
    val title: String = "",
    val desc: String = "",
    val count: Int = 0,
    /** Số đoạn hội thoại (dạng nghe nhiều câu hỏi chung một đoạn); 0 nếu không phải dạng này. */
    val groups: Int = 0
)

@JsonClass(generateAdapter = true)
data class ExamQuestionDto(
    val id: String,
    val mode: String,
    val prompt: String? = null,
    val audio: String? = null,
    val text: String? = null,
    val stem: String? = null,
    val stemPy: String? = null,
    val passage: String? = null,
    val opts: List<String>? = null,
    /** mc: số thứ tự đáp án; tf: true/false. Moshi đọc Any? thành Double hoặc Boolean. */
    val a: Any? = null,
    val toks: List<String>? = null,
    val end: String? = null,
    val answer: String? = null,
    val why: String = "",
    val script: List<ScriptLineDto>? = null,
    val stemVi: String? = null,
    /** Nhóm hội thoại (bài nghe nhiều câu hỏi chung một đoạn). */
    val group: String? = null,
    val gtitle: String? = null,
    val gscene: String? = null,
    val gpos: Int? = null,
    val gsize: Int? = null,
    /** Dòng lời thoại chứa đáp án. */
    val line: Int? = null,
    /** Dạng chữ thiếu bộ phận: vị trí chữ, phần hiện ra, chữ đầy đủ. */
    val mark: Int? = null,
    val shown: String? = null,
    val full: String? = null
)

@JsonClass(generateAdapter = true)
data class ScriptLineDto(val sp: String = "", val zh: String = "", val py: String = "", val vi: String = "")
