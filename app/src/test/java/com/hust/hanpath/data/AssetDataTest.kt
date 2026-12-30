package com.hust.hanpath.data

import com.hust.hanpath.data.content.AnswerKeyDto
import com.hust.hanpath.data.content.ExamIndexDto
import com.hust.hanpath.data.content.ExamQuestionDto
import com.hust.hanpath.data.content.GrammarSlideDto
import com.hust.hanpath.data.content.GrammarViDto
import com.hust.hanpath.data.content.LevelFileDto
import com.hust.hanpath.data.content.ReadingDto
import com.hust.hanpath.data.content.SentenceDto
import com.hust.hanpath.data.content.UnitDto
import com.hust.hanpath.data.content.UnitWordsDto
import com.hust.hanpath.data.local.CharInfoCodec
import com.hust.hanpath.data.local.toEntity
import com.hust.hanpath.data.local.toModel
import com.hust.hanpath.data.repository.toDomain
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import okio.buffer
import okio.source
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.lang.reflect.Type

/**
 * Đọc toàn bộ file JSON trong assets bằng đúng adapter Moshi mà app dùng,
 * để chắc chắn dữ liệu khớp với các lớp DTO (sai kiểu một trường là app lỗi khi chạy).
 */
class AssetDataTest {
    private val moshi = Moshi.Builder().build()
    private val dir = File("src/main/assets/data")

    private fun <T> read(name: String, type: Type): T =
        File(dir, name).source().buffer().use { moshi.adapter<T>(type).fromJson(it)!! }

    private fun listOf(cls: Class<*>) = Types.newParameterizedType(List::class.java, cls)
    private fun mapOf(value: Type) = Types.newParameterizedType(Map::class.java, String::class.java, value)

    @Test
    fun vocabulary_allLevelsParseAndMap() {
        var total = 0
        for (lv in 1..7) {
            val file: LevelFileDto = read("hsk$lv.json", LevelFileDto::class.java)
            assertEquals(lv, file.level)
            file.words.forEachIndexed { i, w ->
                val model = w.toEntity(lv, i).toModel()
                assertEquals(w.h, model.hanzi)
                assertEquals(w.chars.orEmpty().size, model.chars.size)
            }
            total += file.words.size
        }
        assertEquals(10_969, total)
    }

    @Test
    fun charInfoCodec_roundTrip() {
        val file: LevelFileDto = read("hsk1.json", LevelFileDto::class.java)
        val entity = file.words.first().toEntity(1, 0)
        assertEquals(entity.charsInfo, CharInfoCodec.encode(CharInfoCodec.decode(entity.charsInfo)))
    }

    @Test
    fun sentencesAndReadings_parse() {
        for (lv in 1..7) {
            val map: Map<String, List<SentenceDto>> = read("sentences$lv.json", mapOf(listOf(SentenceDto::class.java)))
            assertTrue(map.isNotEmpty())
        }
        val readings: List<ReadingDto> = read("readings.json", listOf(ReadingDto::class.java))
        assertEquals(102, readings.size)
    }

    @Test
    fun courseUnits_parse() {
        val units: List<UnitDto> = read("giaotrinh.json", listOf(UnitDto::class.java))
        assertEquals(9, units.size)
        val slides: Map<String, List<GrammarSlideDto>> = read("giang.json", mapOf(listOf(GrammarSlideDto::class.java)))
        assertTrue(slides.values.flatten().all { it.check.all { c -> c.a in c.opts.indices } })
        val keys: Map<String, Map<String, AnswerKeyDto>> = read("dapan.json", mapOf(mapOf(AnswerKeyDto::class.java)))
        assertEquals(9, keys.size)
        val words: Map<String, UnitWordsDto> = read("unitwords.json", mapOf(UnitWordsDto::class.java))
        assertEquals(9, words.size)
        val vi: GrammarViDto = read("grammar-vi.json", GrammarViDto::class.java)
        assertTrue(vi.cat.isNotEmpty())
    }

    @Test
    fun examQuestions_allConvertToDomain() {
        val index: ExamIndexDto = read("luyende.json", ExamIndexDto::class.java)
        assertEquals(7, index.levels.size)
        var total = 0
        var converted = 0
        for (lv in 1..7) {
            val sets: Map<String, List<ExamQuestionDto>> = read("luyende-$lv.json", mapOf(listOf(ExamQuestionDto::class.java)))
            index.levels[lv.toString()].orEmpty().forEach { s -> assertTrue("thiếu bộ ${s.key}", sets.containsKey(s.key)) }
            sets.values.flatten().forEach { q ->
                total++
                if (q.toDomain() != null) converted++
            }
        }
        assertEquals("mọi câu hỏi đều đọc được", total, converted)
    }

    /**
     * Ba chỗ dữ liệu dễ bị đọc thiếu, từng làm câu hỏi sai hoặc lộ đáp án:
     * pinyin của câu viết chữ nằm riêng (stemPy), chữ thiếu bộ phận (mark/shown/full), nhóm hội thoại (group/gpos).
     */
    @Test
    fun examQuestions_extraFieldsMapped() {
        for (lv in 1..7) {
            val sets: Map<String, List<ExamQuestionDto>> = read("luyende-$lv.json", mapOf(listOf(ExamQuestionDto::class.java)))
            sets["viet-pinyin"].orEmpty().map { it.toDomain() as com.hust.hanpath.domain.exam.ExamQuestion.Type }.forEach { q ->
                // Chỗ trống không ghi pinyin thì pinyin phải có ở stemPinyin, nếu không người học không có đề để làm.
                if (Regex("（\\s*）").containsMatchIn(q.stem)) assertTrue("thiếu pinyin: ${q.id}", !q.stemPinyin.isNullOrBlank())
            }
            sets["viet-bo-phan"].orEmpty().map { it.toDomain() as com.hust.hanpath.domain.exam.ExamQuestion.MultipleChoice }.forEach { q ->
                val part = q.missingPart
                assertTrue("thiếu dữ liệu bộ phận: ${q.id}", part != null)
                val chars = q.stem!!.codePoints().toArray()
                assertEquals("chữ đánh dấu phải là chữ đầy đủ", part!!.full.codePointAt(0), chars[part.mark])
            }
            val dialogs = sets["nghe-hoi-thoai"].orEmpty().map { it.toDomain() as com.hust.hanpath.domain.exam.ExamQuestion.MultipleChoice }
            assertTrue("HSK $lv có bài hội thoại", dialogs.isNotEmpty())
            dialogs.groupBy { it.dialog!!.groupId }.forEach { (group, qs) ->
                assertEquals("vị trí câu trong đoạn $group", (1..qs.size).toList(), qs.map { it.dialog!!.position }.sorted())
                assertTrue(qs.all { it.dialog!!.size == qs.size })
            }
        }
    }

    /**
     * Chạy thử cách chọn câu (ExamRound) trên dữ liệu thật của cả 7 cấp, nhiều lần xáo khác nhau:
     * lượt thường không trùng câu và không quá 10 câu (trừ khi một đoạn hội thoại dài hơn),
     * đoạn hội thoại luôn liền mạch, đề tổng hợp đủ ba phần theo đúng thứ tự.
     * Kèm hai kiểm tra dữ liệu: câu sắp xếp có đủ chữ của đáp án, câu đúng/sai khớp với câu nghe.
     */
    @Test
    fun examRounds_onRealData() {
        val index: ExamIndexDto = read("luyende.json", ExamIndexDto::class.java)
        for (lv in 1..7) {
            val raw: Map<String, List<ExamQuestionDto>> = read("luyende-$lv.json", mapOf(listOf(ExamQuestionDto::class.java)))
            val banks = index.levels[lv.toString()].orEmpty().map { it.skill to raw[it.key].orEmpty().mapNotNull { q -> q.toDomain() } }
            banks.flatMap { it.second }.forEach { q ->
                when (q) {
                    is com.hust.hanpath.domain.exam.ExamQuestion.Order ->
                        assertEquals("chữ của câu sắp xếp ${q.id}", q.answer.toList().sorted(), q.tokens.joinToString("").toList().sorted())
                    is com.hust.hanpath.domain.exam.ExamQuestion.TrueFalse -> {
                        val same = q.text.filter { it.isLetterOrDigit() } == q.audio.orEmpty().filter { it.isLetterOrDigit() }
                        assertEquals("đáp án đúng/sai ${q.id}", same, q.answer)
                    }
                    else -> Unit
                }
            }
            repeat(10) { seed ->
                banks.forEach { (_, bank) ->
                    val round = com.hust.hanpath.domain.exam.ExamRound.pick(bank, kotlin.random.Random(seed))
                    val biggestGroup = bank.groupBy { (it as? com.hust.hanpath.domain.exam.ExamQuestion.MultipleChoice)?.dialog?.groupId ?: it.id }
                        .values.maxOf { it.size }
                    assertTrue(round.isNotEmpty())
                    assertTrue(round.size <= maxOf(com.hust.hanpath.domain.exam.ExamRound.ROUND_SIZE, biggestGroup))
                    assertEquals(round.size, round.map { it.id }.toSet().size)
                    assertDialogsContiguous(round)
                }
                val mixed = com.hust.hanpath.domain.exam.ExamRound.mixed(banks, kotlin.random.Random(seed))
                assertEquals("HSK $lv: thứ tự phần", listOf("nghe", "doc", "viet"), mixed.map { it.skill }.distinct())
                assertTrue("HSK $lv: ${mixed.size} câu", mixed.size in 15..25)
                assertDialogsContiguous(mixed.map { it.question })
            }
        }
    }

    private fun assertDialogsContiguous(round: List<com.hust.hanpath.domain.exam.ExamQuestion>) {
        val groups = round.map { (it as? com.hust.hanpath.domain.exam.ExamQuestion.MultipleChoice)?.dialog }
        groups.filterNotNull().groupBy { it.groupId }.forEach { (id, list) ->
            assertEquals("đoạn $id đủ câu", list.first().size, list.size)
            assertEquals("đoạn $id đúng thứ tự", (1..list.size).toList(), list.map { it.position })
            val first = groups.indexOfFirst { it?.groupId == id }
            assertTrue("đoạn $id liền nhau", groups.subList(first, first + list.size).all { it?.groupId == id })
        }
    }

    /** Mọi lời giải theo mẫu "Câu: … Nghĩa từng từ: …" đều tách được, để không còn lời giải hiện thành một khối chữ. */
    @Test
    fun examExplanations_parse() {
        var structured = 0
        for (lv in 1..7) {
            val raw: Map<String, List<ExamQuestionDto>> = read("luyende-$lv.json", mapOf(listOf(ExamQuestionDto::class.java)))
            raw.values.flatten().forEach { q ->
                val e = com.hust.hanpath.domain.exam.Explanation.parse(q.why)
                if ("Nghĩa từng từ:" in q.why) {
                    assertTrue("không tách được nghĩa từng từ: ${q.id}", e.glosses.isNotEmpty())
                    structured++
                }
                if ("Câu: " in q.why) assertTrue("không tách được câu mẫu: ${q.id}", !e.sentence.isNullOrBlank())
                assertTrue("lời giải rỗng sau khi tách: ${q.id}", q.why.isBlank() || e.lead.isNotBlank() || e.sentence != null || e.glosses.isNotEmpty())
            }
        }
        assertTrue("chỉ tách được $structured lời giải", structured > 9_000)
    }
}
