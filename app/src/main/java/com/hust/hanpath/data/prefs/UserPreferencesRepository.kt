package com.hust.hanpath.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.hust.hanpath.domain.srs.Skill
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

/** Cài đặt người dùng: lưu dạng khoá–giá trị bằng Preferences DataStore (Bài 9). */
data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val showPinyin: Boolean = true,
    /** Tốc độ giọng đọc: 0.5 (chậm) … 1.2 (nhanh). */
    val speechRate: Float = 0.9f,
    /** Số từ mới mục tiêu mỗi ngày. */
    val dailyGoal: Int = 15,
    /** Kỹ năng được đưa vào phiên ôn tập. */
    val reviewSkills: Set<Skill> = Skill.entries.toSet(),
    /** Phiên bản dữ liệu từ vựng đã nạp vào Room (0 = chưa nạp). */
    val seededVersion: Int = 0,
    /** Bật nhắc học hằng ngày (WorkManager). */
    val reminderEnabled: Boolean = false,
    /** Giờ nhắc học, 0–23 theo giờ máy. */
    val reminderHour: Int = 20,
    /** Tên gọi người học muốn Bao dùng khi chào (có thể để trống). */
    val displayName: String = "",
    /** Ảnh đại diện chọn trong trang Hồ sơ (khoá con vật, vd. "panda"). */
    val avatar: String = DEFAULT_AVATAR,
    /** Cấp HSK người học đặt làm mục tiêu (1–7, 7 = HSK 7–9). */
    val targetLevel: Int = 3
)

class UserPreferencesRepository(private val dataStore: DataStore<Preferences>) {

    private companion object {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SHOW_PINYIN = booleanPreferencesKey("show_pinyin")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val DAILY_GOAL = intPreferencesKey("daily_goal")
        val REVIEW_SKILLS = stringSetPreferencesKey("review_skills")
        val SEEDED_VERSION = intPreferencesKey("seeded_version")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val AVATAR = stringPreferencesKey("avatar")
        val TARGET_LEVEL = intPreferencesKey("target_level")
    }

    val preferences: Flow<UserPreferences> = dataStore.data
        .catch { e ->
            // File cài đặt hỏng thì dùng mặc định thay vì làm sập app.
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { p ->
            UserPreferences(
                themeMode = p[THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                    ?: ThemeMode.SYSTEM,
                showPinyin = p[SHOW_PINYIN] ?: true,
                speechRate = p[SPEECH_RATE] ?: 0.9f,
                dailyGoal = p[DAILY_GOAL] ?: 15,
                reviewSkills = p[REVIEW_SKILLS]?.map { Skill.fromKey(it) }?.toSet()?.ifEmpty { null }
                    ?: Skill.entries.toSet(),
                seededVersion = p[SEEDED_VERSION] ?: 0,
                reminderEnabled = p[REMINDER_ENABLED] ?: false,
                reminderHour = p[REMINDER_HOUR] ?: 20,
                displayName = p[DISPLAY_NAME].orEmpty(),
                avatar = p[AVATAR] ?: DEFAULT_AVATAR,
                targetLevel = p[TARGET_LEVEL] ?: 3
            )
        }

    suspend fun current(): UserPreferences = preferences.first()

    suspend fun setReminder(enabled: Boolean, hour: Int) {
        dataStore.edit {
            it[REMINDER_ENABLED] = enabled
            it[REMINDER_HOUR] = hour.coerceIn(0, 23)
        }
    }

    suspend fun setDisplayName(name: String) {
        dataStore.edit { it[DISPLAY_NAME] = name.trim().take(MAX_NAME) }
    }

    suspend fun setAvatar(key: String) {
        dataStore.edit { it[AVATAR] = key }
    }

    suspend fun setTargetLevel(level: Int) {
        dataStore.edit { it[TARGET_LEVEL] = level.coerceIn(1, 7) }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[THEME_MODE] = mode.name }
    }

    suspend fun setShowPinyin(show: Boolean) {
        dataStore.edit { it[SHOW_PINYIN] = show }
    }

    suspend fun setSpeechRate(rate: Float) {
        dataStore.edit { it[SPEECH_RATE] = rate.coerceIn(0.5f, 1.2f) }
    }

    suspend fun setDailyGoal(goal: Int) {
        dataStore.edit { it[DAILY_GOAL] = goal.coerceIn(5, 50) }
    }

    /** Bật/tắt một kỹ năng; luôn giữ ít nhất một kỹ năng. */
    suspend fun toggleReviewSkill(skill: Skill, enabled: Boolean) {
        dataStore.edit { p ->
            val current = p[REVIEW_SKILLS]?.toSet() ?: Skill.entries.map { it.key }.toSet()
            val next = if (enabled) current + skill.key else current - skill.key
            if (next.isNotEmpty()) p[REVIEW_SKILLS] = next
        }
    }

    suspend fun setSeededVersion(version: Int) {
        dataStore.edit { it[SEEDED_VERSION] = version }
    }
}

/** Ảnh đại diện mặc định: gấu trúc, giống linh vật Bao. */
const val DEFAULT_AVATAR = "panda"

/** Tên gọi tối đa 24 ký tự để lời chào không xuống quá nhiều dòng. */
const val MAX_NAME = 24
