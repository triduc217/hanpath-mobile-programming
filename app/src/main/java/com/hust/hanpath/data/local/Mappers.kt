package com.hust.hanpath.data.local

import com.hust.hanpath.data.content.WordDto
import com.hust.hanpath.domain.model.CharInfo
import com.hust.hanpath.domain.model.Word
import com.hust.hanpath.domain.srs.Skill
import com.hust.hanpath.domain.srs.SrsCard
import com.hust.hanpath.domain.text.TextUtils

/** Lưu danh sách [CharInfo] vào một cột TEXT: trường cách nhau bởi U+001F, chữ cách nhau bởi U+001E. */
object CharInfoCodec {
    private const val FIELD = '\u001F'
    private const val RECORD = '\u001E'

    fun encode(chars: List<CharInfo>): String =
        chars.joinToString(RECORD.toString()) {
            listOf(it.char, it.radical, it.decomposition, it.explain).joinToString(FIELD.toString())
        }

    fun decode(text: String): List<CharInfo> =
        if (text.isEmpty()) emptyList()
        else text.split(RECORD).map { rec ->
            val f = rec.split(FIELD)
            CharInfo(f.getOrElse(0) { "" }, f.getOrElse(1) { "" }, f.getOrElse(2) { "" }, f.getOrElse(3) { "" })
        }
}

fun WordDto.toEntity(level: Int, ord: Int): WordEntity {
    val vi = vi.orEmpty()
    return WordEntity(
        id = id,
        level = level,
        ord = ord,
        hanzi = h,
        traditional = t ?: h,
        pinyin = p,
        pinyinKey = TextUtils.pinyinKey(p),
        meaningVi = vi,
        meaningEn = m,
        viKey = TextUtils.foldVietnamese(vi),
        pos = pos.joinToString(","),
        charsInfo = CharInfoCodec.encode(
            chars.orEmpty().map { CharInfo(it.c, it.r.orEmpty(), it.d.orEmpty(), it.e.orEmpty()) }
        )
    )
}

fun WordEntity.toModel() = Word(
    id = id,
    level = level,
    order = ord,
    hanzi = hanzi,
    traditional = traditional,
    pinyin = pinyin,
    meaningVi = meaningVi,
    meaningEn = meaningEn,
    partsOfSpeech = if (pos.isBlank()) emptyList() else pos.split(","),
    chars = CharInfoCodec.decode(charsInfo)
)

fun SrsCardEntity.toModel() = SrsCard(
    wordId = wordId,
    skill = Skill.fromKey(skill),
    ease = ease,
    intervalDays = intervalDays,
    reps = reps,
    lapses = lapses,
    due = due,
    updated = updated
)

fun SrsCard.toEntity() = SrsCardEntity(
    id = id,
    wordId = wordId,
    skill = skill.key,
    ease = ease,
    intervalDays = intervalDays,
    reps = reps,
    lapses = lapses,
    due = due,
    updated = updated
)
