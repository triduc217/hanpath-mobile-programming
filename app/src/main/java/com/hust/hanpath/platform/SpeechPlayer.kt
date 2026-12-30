package com.hust.hanpath.platform

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.hust.hanpath.domain.text.TextUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Phát âm tiếng Trung.
 * - Từ HSK 1–2 có file ghi âm người thật đóng gói trong assets/audio: phát bằng MediaPlayer.
 * - Câu và các từ còn lại: dùng giọng đọc TextToSpeech của máy (zh-CN), chạy offline.
 */
class SpeechPlayer(context: Context, private val hasAudio: (String) -> Boolean) {

    enum class Status { INITIALIZING, READY, MISSING_VOICE, UNAVAILABLE }

    private val appContext = context.applicationContext
    private val _status = MutableStateFlow(Status.INITIALIZING)
    val status: StateFlow<Status> = _status.asStateFlow()

    /** Đang đọc câu/đoạn nào (để tô sáng dòng hội thoại). */
    private val _speakingId = MutableStateFlow<String?>(null)
    val speakingId: StateFlow<String?> = _speakingId.asStateFlow()

    /** Tốc độ đọc lấy từ cài đặt (DataStore). */
    var rate: Float = 0.9f

    private var player: MediaPlayer? = null

    private val tts: TextToSpeech = TextToSpeech(appContext) { code ->
        _status.value = if (code == TextToSpeech.SUCCESS) configureVoice() else Status.UNAVAILABLE
    }

    private fun configureVoice(): Status {
        val result = tts.setLanguage(Locale.SIMPLIFIED_CHINESE)
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _speakingId.value = utteranceId
            }

            override fun onDone(utteranceId: String?) {
                if (_speakingId.value == utteranceId) _speakingId.value = null
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _speakingId.value = null
            }
        })
        return when (result) {
            TextToSpeech.LANG_MISSING_DATA, TextToSpeech.LANG_NOT_SUPPORTED -> Status.MISSING_VOICE
            else -> Status.READY
        }
    }

    /** Đọc một từ: ưu tiên ghi âm người thật nếu có. [slow] = đọc chậm để nghe rõ thanh điệu. */
    fun speakWord(hanzi: String, slow: Boolean = false) {
        val file = "${TextUtils.audioKey(hanzi)}.mp3"
        if (hasAudio(file) && playAsset("audio/$file", slow)) return
        speak(hanzi, slow = slow)
    }

    /** Đọc một câu bằng giọng máy. [id] dùng để biết dòng nào đang được đọc. */
    fun speak(text: String, slow: Boolean = false, id: String = text, queue: Boolean = false) {
        if (_status.value != Status.READY) return
        if (!queue) stopPlayer()
        tts.setSpeechRate(if (slow) 0.55f else rate)
        tts.speak(text, if (queue) TextToSpeech.QUEUE_ADD else TextToSpeech.QUEUE_FLUSH, null, id)
    }

    /** Đọc liên tiếp nhiều dòng (bài nghe hội thoại). */
    fun speakLines(lines: List<Pair<String, String>>, slow: Boolean = false) {
        lines.forEachIndexed { i, (id, text) -> speak(text, slow, id, queue = i > 0) }
    }

    fun stop() {
        stopPlayer()
        if (_status.value == Status.READY) tts.stop()
        _speakingId.value = null
    }

    private fun playAsset(path: String, slow: Boolean): Boolean = try {
        stop()
        val afd = appContext.assets.openFd(path)
        player = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            setOnCompletionListener { it.release(); if (player === it) player = null }
            prepare()
            if (slow) {
                playbackParams = playbackParams.setSpeed(0.65f)
            }
            start()
        }
        true
    } catch (e: Exception) {
        Log.w("SpeechPlayer", "Không phát được $path", e)
        stopPlayer()
        false
    }

    private fun stopPlayer() {
        player?.let {
            runCatching { it.stop() }
            it.release()
        }
        player = null
    }
}
