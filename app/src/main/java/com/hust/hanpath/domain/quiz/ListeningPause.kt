package com.hust.hanpath.domain.quiz

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * "Không nghe được lúc này" (review 1.7): người học ở chỗ phải giữ im lặng thì tạm bỏ câu nghe
 * trong [MINUTES] phút, giống Duolingo. Câu bị bỏ không tính đúng hay sai.
 * Chỉ giữ trong bộ nhớ: tắt hẳn app là câu nghe bật lại, không cần thêm cài đặt.
 */
object ListeningPause {
    const val MINUTES = 15
    private const val DURATION_MS = MINUTES * 60_000L

    private val until = MutableStateFlow(0L)
    val pausedUntil: StateFlow<Long> = until.asStateFlow()

    fun pause(nowMs: Long = System.currentTimeMillis()) {
        until.value = nowMs + DURATION_MS
    }

    fun resume() {
        until.value = 0L
    }

    fun isPaused(nowMs: Long = System.currentTimeMillis()): Boolean = nowMs < until.value
}
