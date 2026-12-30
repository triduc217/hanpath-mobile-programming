package com.hust.hanpath.data.repository

import com.hust.hanpath.data.content.AnswerKeyDto
import com.hust.hanpath.data.content.AssetContentSource
import com.hust.hanpath.data.content.ExamQuestionDto
import com.hust.hanpath.data.content.GrammarSlideDto
import com.hust.hanpath.data.content.ReadingDto
import com.hust.hanpath.data.content.UnitDto
import com.hust.hanpath.domain.exam.DialogContext
import com.hust.hanpath.domain.exam.DialogLine
import com.hust.hanpath.domain.exam.MissingPart
import com.hust.hanpath.domain.exam.ExamQuestion
import com.hust.hanpath.domain.model.ExamSet
import com.hust.hanpath.domain.model.ExampleSentence
import com.hust.hanpath.domain.model.Gloss
import com.hust.hanpath.domain.model.GrammarPoint
import com.hust.hanpath.domain.model.Reading
import com.hust.hanpath.domain.model.ReadingSentence
import com.hust.hanpath.domain.model.ReadingWord

/** Nội dung bài học chỉ đọc (giáo trình, bài giảng, bài đọc, câu ví dụ, đề luyện) lấy từ assets. */
interface ContentRepository {
    suspend fun examples(wordId: String, limit: Int = 5): List<ExampleSentence>
    suspend fun grammarPoints(level: Int): List<GrammarPoint>
    suspend fun readings(): List<Reading>
    suspend fun reading(id: String): Reading?
    suspend fun units(): List<UnitDto>
    suspend fun unit(n: Int): UnitDto?
    suspend fun grammarSlides(unit: Int): List<GrammarSlideDto>
    suspend fun answerKeys(unit: Int): Map<Int, AnswerKeyDto>
    suspend fun examSets(level: Int): List<ExamSet>
    suspend fun examQuestions(level: Int, setKey: String): List<ExamQuestion>
    fun hasAudio(fileName: String): Boolean
    /** Mã từ → ảnh minh hoạ (rỗng nếu không có dữ liệu ảnh). */
    suspend fun vocabImages(): Map<String, String> = emptyMap()
}

class AssetContentRepository(private val source: AssetContentSource) : ContentRepository {

    override suspend fun examples(wordId: String, limit: Int): List<ExampleSentence> {
        // Id từ có dạng "3-0123": số trước dấu gạch là cấp HSK.
        val level = wordId.substringBefore('-').toIntOrNull() ?: return emptyList()
        if (level !in 1..7) return emptyList()
        return source.sentences(level)[wordId].orEmpty().take(limit).map { s ->
            ExampleSentence(s.hz, s.py, s.g.map { Gloss(it.w, it.vi) })
        }
    }

    override suspend fun grammarPoints(level: Int): List<GrammarPoint> {
        val vi = source.grammarVi()
        fun norm(s: String) = s.filterNot { it.isWhitespace() }
        return source.grammar(level).map { g ->
            val cat = norm(g.cat)
            val content = g.content.trim()
            val contentVi = vi.content[norm(content)].orEmpty()
            val groupVi = vi.cat[cat]
            if (groupVi != null) {
                GrammarPoint(
                    category = groupVi,
                    categoryZh = g.cat.trim(),
                    detail = vi.detail[norm(g.detail)] ?: g.detail.trim(),
                    content = content,
                    contentVi = contentVi
                )
            } else {
                // Tên nhóm trong dữ liệu thực ra là một mẫu câu cố định: hiện nguyên mẫu câu.
                GrammarPoint(
                    category = "Cấu trúc cố định",
                    categoryZh = "固定格式",
                    detail = g.cat.trim(),
                    content = listOf(g.detail.trim(), content).filter { it.isNotEmpty() }.joinToString(" · "),
                    contentVi = contentVi
                )
            }
        }
    }

    override suspend fun readings(): List<Reading> = source.readings().map { it.toModel() }

    override suspend fun reading(id: String): Reading? =
        source.readings().firstOrNull { it.id == id }?.toModel()

    override suspend fun units(): List<UnitDto> = source.units()

    override suspend fun unit(n: Int): UnitDto? = source.units().firstOrNull { it.n == n }

    override suspend fun grammarSlides(unit: Int): List<GrammarSlideDto> =
        source.grammarSlides()[unit.toString()].orEmpty()

    override suspend fun answerKeys(unit: Int): Map<Int, AnswerKeyDto> =
        source.answerKeys()[unit.toString()].orEmpty()
            .mapNotNull { (k, v) -> k.toIntOrNull()?.let { it to v } }
            .toMap()

    override suspend fun examSets(level: Int): List<ExamSet> =
        source.examIndex().levels[level.toString()].orEmpty().map {
            ExamSet(level, it.key, it.skill, it.title, it.desc, it.count, it.groups)
        }

    override suspend fun examQuestions(level: Int, setKey: String): List<ExamQuestion> =
        source.examSets(level)[setKey].orEmpty().mapNotNull { it.toDomain() }

    override fun hasAudio(fileName: String): Boolean = source.hasAudio(fileName)

    override suspend fun vocabImages(): Map<String, String> = runCatching { source.vocabImages() }.getOrDefault(emptyMap())
}

private fun ReadingDto.toModel() = Reading(
    id = id,
    level = level,
    title = title.hz,
    titlePinyin = title.py,
    charCount = chars,
    sentences = sents.map { s ->
        ReadingSentence(
            hanzi = s.hz,
            glosses = s.g.map { Gloss(it.w, it.vi) },
            words = s.w.map { ReadingWord(it.hz, it.py, it.vi) }
        )
    }
)

/**
 * Chuyển câu hỏi JSON sang model domain; câu thiếu dữ liệu thì bỏ qua (trả null).
 * Đề bài trống thì giao diện tự dùng câu mặc định trong strings.xml (xem promptText()).
 */
internal fun ExamQuestionDto.toDomain(): ExamQuestion? = when (mode) {
    "mc" -> {
        val options = opts.orEmpty()
        val index = (a as? Number)?.toInt()
        if (options.isEmpty() || index == null || index !in options.indices) null
        else ExamQuestion.MultipleChoice(
            id = id,
            prompt = prompt.orEmpty(),
            explain = why,
            audio = audio,
            stem = stem,
            stemPinyin = stemPy,
            passage = passage,
            script = script.orEmpty().map { DialogLine(it.sp, it.zh, it.py, it.vi) },
            options = options,
            answer = index,
            stemTranslation = stemVi,
            dialog = if (group != null && gpos != null && gsize != null)
                DialogContext(group, gtitle.orEmpty(), gscene.orEmpty(), gpos, gsize) else null,
            answerLine = line,
            missingPart = if (mark != null && shown != null && full != null) MissingPart(mark, shown, full) else null
        )
    }
    "tf" -> {
        val value = a as? Boolean
        if (value == null || text == null) null
        else ExamQuestion.TrueFalse(
            id = id,
            prompt = prompt.orEmpty(),
            explain = why,
            audio = audio,
            text = text,
            answer = value
        )
    }
    "order" -> {
        val tokens = toks.orEmpty()
        if (tokens.isEmpty() || answer == null) null
        else ExamQuestion.Order(id, prompt.orEmpty(), why, tokens, end.orEmpty(), answer)
    }
    "type" -> {
        if (answer == null || stem == null) null
        else ExamQuestion.Type(id, prompt.orEmpty(), why, stem, answer, stemPinyin = stemPy)
    }
    else -> null
}
