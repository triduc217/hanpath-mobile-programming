package com.hust.hanpath

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hust.hanpath.data.content.WordDto
import com.hust.hanpath.data.local.BookmarkEntity
import com.hust.hanpath.data.local.HanPathDatabase
import com.hust.hanpath.data.local.toEntity
import com.hust.hanpath.data.repository.Clock
import com.hust.hanpath.data.repository.OfflineStudyRepository
import com.hust.hanpath.domain.srs.Grade
import com.hust.hanpath.domain.srs.Skill
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Kiểm thử Room với cơ sở dữ liệu trong bộ nhớ (Bài 9): DAO, câu tra cứu và kho ôn tập.
 * Chạy được cả trên máy tính (Robolectric) lẫn trên điện thoại (androidTest).
 */
@RunWith(AndroidJUnit4::class)
class DatabaseTest {
    private lateinit var db: HanPathDatabase
    private val now = 1_800_000_000_000L
    private val clock = object : Clock {
        override fun now() = now
    }

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, HanPathDatabase::class.java).build()
    }

    @After
    fun closeDb() = db.close()

    private suspend fun seed() {
        db.wordDao().insertAll(
            listOf(
                WordDto("1-0001", "学生", "学生", "xuéshēng", "student", listOf("n"), "học sinh").toEntity(1, 0),
                WordDto("1-0002", "你好", "你好", "nǐ hǎo", "hello", listOf("i"), "xin chào").toEntity(1, 1),
                WordDto("2-0001", "学习", "學習", "xuéxí", "to study", listOf("v"), "học tập").toEntity(2, 0)
            )
        )
    }

    @Test
    fun search_byHanziPinyinAndVietnamese() = runTest {
        seed()
        val dao = db.wordDao()
        val byHan = dao.search(true, "学", "", "", "", 0, 10).first()
        assertEquals(setOf("1-0001", "2-0001"), byHan.map { it.id }.toSet())

        val byPinyin = dao.search(false, "", "nihao", "", "", 0, 10).first()
        assertEquals("1-0002", byPinyin.single().id)

        val byVi = dao.search(false, "", "zzz", "hoc", "", 0, 10).first()
        assertEquals(setOf("1-0001", "2-0001"), byVi.map { it.id }.toSet())

        val level2 = dao.search(true, "学", "", "", "", 2, 10).first()
        assertEquals("2-0001", level2.single().id)
    }

    @Test
    fun learnWords_createsFourCardsAndGradingUpdatesDueDate() = runTest {
        seed()
        val repo = OfflineStudyRepository(db.srsDao(), db.studyDayDao(), clock)
        assertEquals(2, repo.learnWords(listOf("1-0001", "1-0002")))
        assertEquals(0, repo.learnWords(listOf("1-0001"))) // đã có thẻ thì không tạo lại

        val due = repo.dueCards(Skill.entries.toSet(), 50)
        assertEquals(8, due.size)

        val card = due.first { it.skill == Skill.READ && it.wordId == "1-0001" }
        val next = repo.grade(card, Grade.GOOD)
        assertTrue(next.due > now)
        assertEquals(7, repo.dueCards(Skill.entries.toSet(), 50).size)
        assertEquals(2, repo.learnedWordCount().first())
        assertEquals(1, repo.studyDays().first().single().reviews)
    }

    @Test
    fun bookmarks_insertJoinAndDelete() = runTest {
        seed()
        val dao = db.bookmarkDao()
        val b = BookmarkEntity("1-0001", "hay nhầm với 学习", now)
        dao.insert(b)
        val list = dao.all().first()
        assertEquals("学生", list.single().hanzi)
        assertEquals("hay nhầm với 学习", list.single().note)
        dao.delete(b)
        assertEquals(0, dao.count().first())
    }
}
