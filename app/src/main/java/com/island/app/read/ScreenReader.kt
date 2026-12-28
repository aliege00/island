package com.island.app.read

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

/**
 * Android TextToSpeech sarmalayıcısı.
 *
 * Yalnızca cihazda kurulu, internet gerektirmeyen Türkçe sesle okur.
 * Okunan metin kaydedilmez ve loglanmaz.
 */
class ScreenReader(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var engine: TextToSpeech? = null

    /** Metin okuma motorunu başlatır. Başarılıysa `true` döner. */
    suspend fun connect(): Boolean {
        if (engine != null) return true
        return suspendCancellableCoroutine { continuation ->
            var created: TextToSpeech? = null
            continuation.invokeOnCancellation {
                mainHandler.post {
                    val target = created
                    if (engine === target) engine = null
                    target?.shutdown()
                }
            }
            created = TextToSpeech(appContext) { status ->
                val instance = created
                val ready = status == TextToSpeech.SUCCESS && instance != null
                if (ready && continuation.isActive) {
                    engine = instance
                    continuation.resume(true)
                } else {
                    if (engine === instance) engine = null
                    instance?.shutdown()
                    if (continuation.isActive) {
                        continuation.resume(false)
                    }
                }
            }
        }
    }

    /**
     * Cihazda internet gerektirmeyen kurulu bir Türkçe ses varsa seçer ve `true` döner.
     * Yoksa `false` döner.
     */
    fun hasOfflineTurkishVoice(): Boolean {
        val tts = engine ?: return false
        if (tts.isLanguageAvailable(TURKISH) < TextToSpeech.LANG_AVAILABLE) return false

        val localVoices = tts.voices.orEmpty().filter { voice ->
            voice.locale.language == TURKISH.language && !voice.isNetworkConnectionRequired
        }
        val chosen = localVoices.maxByOrNull { it.quality } ?: return false
        return tts.setVoice(chosen) == TextToSpeech.SUCCESS
    }

    /**
     * Metni parçalara bölüp kuyruğa ekler. Okuma bitince, durunca veya hata olunca
     * [onFinished] ana iş parçacığında bir kez çağrılır.
     */
    fun speak(text: String, onFinished: () -> Unit) {
        val tts = engine
        if (tts == null) {
            mainHandler.post(onFinished)
            return
        }

        val chunks = split(text, CHUNK_LIMIT)
        if (chunks.isEmpty()) {
            mainHandler.post(onFinished)
            return
        }

        val completed = AtomicBoolean(false)
        val finish = {
            if (completed.compareAndSet(false, true)) {
                mainHandler.post(onFinished)
            }
        }
        val sessionId = UUID.randomUUID().toString()
        val lastUtteranceId = "$sessionId-${chunks.lastIndex}"

        tts.setOnUtteranceProgressListener(
            object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit

                override fun onDone(utteranceId: String?) {
                    if (utteranceId == lastUtteranceId) finish()
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    finish()
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    finish()
                }

                override fun onStop(utteranceId: String?, interrupted: Boolean) {
                    finish()
                }
            },
        )

        chunks.forEachIndexed { index, chunk ->
            val utteranceId = "$sessionId-$index"
            val mode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val result = tts.speak(chunk, mode, null, utteranceId)
            if (result != TextToSpeech.SUCCESS) {
                finish()
                return
            }
        }
    }

    /** Okumayı durdurur ve motoru kapatır. */
    fun stopAndRelease() {
        val tts = engine
        engine = null
        if (tts != null) {
            tts.setOnUtteranceProgressListener(null)
            tts.stop()
            tts.shutdown()
        }
    }

    private fun split(text: String, maxLength: Int): List<String> {
        val limit = maxLength.coerceAtLeast(1)
        val chunks = mutableListOf<String>()
        var rest = text.trim()

        while (rest.length > limit) {
            var cut = rest.lastIndexOfAny(BREAK_CHARS, limit - 1)
            if (cut <= 0) cut = limit - 1
            val piece = rest.substring(0, cut + 1).trim()
            if (piece.isNotEmpty()) chunks += piece
            rest = rest.substring(cut + 1).trim()
        }
        if (rest.isNotEmpty()) chunks += rest
        return chunks
    }

    private companion object {
        val TURKISH = Locale("tr", "TR")
        val BREAK_CHARS = charArrayOf('\n', '.', '!', '?', ';', ':', ',', ' ')

        // TextToSpeech.getMaxSpeechInputLength() sınırı 4000 karakterdir.
        const val CHUNK_LIMIT = 3500
    }
}
