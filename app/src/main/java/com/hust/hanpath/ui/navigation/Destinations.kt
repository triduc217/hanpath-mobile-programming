package com.hust.hanpath.ui.navigation

import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.hust.hanpath.R

/** Năm màn hình cấp cao nhất, giống 5 tab của bản web. Dùng enum để tránh gõ sai tên route (Bài 7). */
enum class TopLevelDestination(
    val route: String,
    @param:StringRes val labelRes: Int,
    @param:DrawableRes val icon: Int
) {
    TODAY("today", R.string.tab_today, R.drawable.ic_home),
    LEARN("learn", R.string.tab_learn, R.drawable.ic_book),
    PRACTICE("practice", R.string.tab_practice, R.drawable.ic_edit),
    LOOKUP("lookup", R.string.tab_lookup, R.drawable.ic_search),
    PROGRESS("progress", R.string.tab_progress, R.drawable.ic_chart)
}

/** Route của các màn hình con, có tham số. */
object Routes {
    const val ARG_LEVEL = "level"
    const val ARG_INDEX = "index"
    const val ARG_UNIT = "unit"
    const val ARG_WORD_ID = "wordId"
    const val ARG_READING_ID = "readingId"
    const val ARG_SET_KEY = "setKey"

    const val LEVEL = "level/{$ARG_LEVEL}"
    const val LESSON = "lesson/{$ARG_LEVEL}/{$ARG_INDEX}"
    const val UNIT = "unit/{$ARG_UNIT}"
    const val REVIEW = "review"
    const val WORD = "word/{$ARG_WORD_ID}"
    const val READING = "reading/{$ARG_READING_ID}"
    const val EXAM = "exam/{$ARG_LEVEL}/{$ARG_SET_KEY}"
    const val BOOKMARKS = "bookmarks"
    const val PROFILE = "profile"

    fun level(level: Int) = "level/$level"
    fun lesson(level: Int, index: Int) = "lesson/$level/$index"
    fun unit(unit: Int) = "unit/$unit"
    fun word(id: String) = "word/${Uri.encode(id)}"
    fun reading(id: String) = "reading/${Uri.encode(id)}"
    fun exam(level: Int, setKey: String) = "exam/$level/${Uri.encode(setKey)}"

    /** Màn hình tập trung (đang học / làm bài): ẩn thanh điều hướng để khỏi bấm nhầm. */
    val focusRoutes = setOf(LESSON, REVIEW, EXAM)
}
