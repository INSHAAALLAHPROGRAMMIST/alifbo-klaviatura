package uz.alifbo.klaviatura

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import java.io.File
import java.util.concurrent.Executors

/**
 * Yozib oliş va matnga aylantiriş. Model faqat kerak bölganda yuklanadi (gapirayotgan paytda) va
 * [IDLE_MS] işlatilmasa xotiradan böşatiladi (taxminan 600 MB). Hamma metodlar asosiy oqimdan çaqiriladi.
 */
class VoiceInput(private val modelDir: File) {
    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()

    /** Faqat [worker] oqimida işlatiladi. */
    private var engine: OvozStt? = null

    private var recording: Recording? = null

    /** Bekor qilinganda oşadi: eski natija e'tiborsiz qoldiriladi. */
    private var generation = 0

    val listening: Boolean get() = recording != null

    private val unload = Runnable {
        if (!worker.isShutdown) worker.execute { closeEngine() }
    }

    /**
     * Yozib olişni boşlaydi. [onLevel] — ovoz balandligi (0..1) va soniyalar; [onStop] — yozuv tugadi
     * (tugma yoki vaqt çegarasi), endi matnga aylantirilyapti; [onResult] — matn yoki xato.
     */
    fun start(onLevel: (Float, Int) -> Unit, onStop: () -> Unit, onResult: (Result<String>) -> Unit) {
        cancel()
        main.removeCallbacks(unload)
        val gen = generation
        // model gapirayotgan paytda fonda tayyorlanadi
        worker.execute { runCatching { load() } }
        recording = Recording(
            onLevel = { level, seconds -> main.post { if (gen == generation) onLevel(level, seconds) } },
            onEnd = { pcm ->
                main.post {
                    if (gen != generation) return@post
                    recording = null
                    pcm.onFailure {
                        scheduleUnload()
                        onResult(Result.failure(it))
                    }
                    pcm.onSuccess { x ->
                        onStop()
                        worker.execute {
                            val result = runCatching { load().text(x) }
                            main.post {
                                scheduleUnload()
                                if (gen == generation) onResult(result)
                            }
                        }
                    }
                }
            },
        ).also { it.start() }
    }

    /** Yozib olişni tugatadi; natija [start] dagi onResult'ga keladi. */
    fun finish() {
        recording?.stopRequested = true
    }

    /** Yozuv (yoki hisoblanayotgan natija) taşlab yuboriladi. */
    fun cancel() {
        generation++
        recording?.stopRequested = true
        recording = null
        scheduleUnload()
    }

    /** Xotira taqçil bölsa modelni darhol böşatadi (yozib olinmayotgan bölsa). */
    fun trim() {
        if (recording == null) {
            main.removeCallbacks(unload)
            unload.run()
        }
    }

    fun release() {
        cancel()
        main.removeCallbacks(unload)
        worker.execute { closeEngine() }
        worker.shutdown()
    }

    private fun scheduleUnload() {
        main.removeCallbacks(unload)
        main.postDelayed(unload, IDLE_MS)
    }

    private fun load(): OvozStt = engine ?: OvozStt(modelDir).also { engine = it }

    private fun closeEngine() {
        engine?.close()
        engine = null
    }

    private class Recording(
        private val onLevel: (Float, Int) -> Unit,
        private val onEnd: (Result<ShortArray>) -> Unit,
    ) : Thread("soz-voice") {
        @Volatile
        var stopRequested = false

        override fun run() = onEnd(runCatching { record() })

        @SuppressLint("MissingPermission")
        private fun record(): ShortArray {
            val min = AudioRecord.getMinBufferSize(VoiceText.SR, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            val rec = AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION, VoiceText.SR,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(min, VoiceText.SR),
            )
            try {
                check(rec.state == AudioRecord.STATE_INITIALIZED) { "mikrofon oçilmadi" }
                val all = ShortArray(VoiceText.SR * MAX_SECONDS)
                var n = 0
                rec.startRecording()
                while (!stopRequested && n < all.size) {
                    val k = rec.read(all, n, minOf(VoiceText.SR / 10, all.size - n))
                    check(k >= 0) { "mikrofon xatosi $k" }
                    var sum = 0.0
                    for (i in n until n + k) sum += all[i].toDouble() * all[i]
                    n += k
                    if (k > 0) onLevel((kotlin.math.sqrt(sum / k) / 6000).toFloat().coerceIn(0f, 1f), n / VoiceText.SR)
                }
                rec.stop()
                return all.copyOf(n)
            } finally {
                rec.release()
            }
        }
    }

    companion object {
        const val MAX_SECONDS = 120
        private const val IDLE_MS = 60_000L
    }
}
