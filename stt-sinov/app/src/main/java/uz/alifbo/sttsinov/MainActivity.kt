package uz.alifbo.sttsinov

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.ActivityManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File
import java.util.Locale
import java.util.concurrent.Executors

/** Bitta ekran: yozib oliş, matn, ölçovlar. */
class MainActivity : Activity() {
    private val işçi = Executors.newSingleThreadExecutor()
    private var stt: OvozStt? = null
    private var dir: File? = null
    private var oxirgi: ShortArray? = null
    @Volatile private var yozyapti = false

    private lateinit var holat: TextView
    private lateinit var matn: TextView
    private lateinit var ölçov: TextView
    private lateinit var yozBtn: Button
    private lateinit var tezlikBtn: Button

    private val jurnal = StringBuilder()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dp = resources.displayMetrics.density
        fun px(n: Int) = (n * dp).toInt()

        holat = TextView(this).apply { textSize = 16f }
        yozBtn = Button(this).apply {
            text = "Gapiriş"
            textSize = 20f
            isEnabled = false
            setOnClickListener { if (yozyapti) yozyapti = false else boşla() }
        }
        matn = TextView(this).apply {
            textSize = 20f
            setTextIsSelectable(true)
            setPadding(0, px(16), 0, px(16))
        }
        tezlikBtn = Button(this).apply {
            text = "Tezlikni ölçaş: 1, 2, 4 oqim"
            isEnabled = false
            setOnClickListener { tezlik() }
        }
        val nusxa = Button(this).apply {
            text = "Hisobotni nusxalaş"
            setOnClickListener {
                getSystemService(ClipboardManager::class.java)
                    .setPrimaryClip(ClipData.newPlainText("STT", hisobot()))
                holat.text = "Hisobot nusxalandi"
            }
        }
        ölçov = TextView(this).apply {
            textSize = 14f
            setTextIsSelectable(true)
        }
        val ustun = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(16), px(16), px(16), px(16))
            for (v in listOf<View>(holat, yozBtn, matn, tezlikBtn, nusxa, ölçov)) addView(v)
        }
        setContentView(ScrollView(this).apply {
            fitsSystemWindows = true
            addView(ustun)
        })
        yukla()
    }

    private fun yukla() {
        holat.text = "Model tayyorlanyapti (birinçi marta uzoqroq)…"
        işçi.execute {
            try {
                var t = SystemClock.elapsedRealtime()
                val d = OvozStt.tayyorla(this)
                val köçiriş = soniya(t)
                t = SystemClock.elapsedRealtime()
                stt = OvozStt(d, OQIM)
                dir = d
                val yuklaş = soniya(t)
                runOnUiThread {
                    yoz("Model köçiriş: $köçiriş s, yuklaş: $yuklaş s, xotira: ${xotira()}")
                    holat.text = "Tayyor. Gapiring."
                    yozBtn.isEnabled = true
                }
            } catch (e: Throwable) {
                runOnUiThread { holat.text = "Xato: $e" }
            }
        }
    }

    private fun boşla() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1)
            return
        }
        yozyapti = true
        yozBtn.text = "Töxtatiş"
        tezlikBtn.isEnabled = false
        holat.text = "Yozyapti…"
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        işçi.execute {
            try {
                val x = yozibOl()
                oxirgi = x
                runOnUiThread {
                    yozBtn.isEnabled = false
                    holat.text = "Matnga aylantiryapti…"
                }
                val t = SystemClock.elapsedRealtime()
                val natija = Matn.yangiAlifbo(stt!!.matn(x))
                val vaqt = (SystemClock.elapsedRealtime() - t) / 1000.0
                val uzunlik = x.size.toDouble() / Matn.SR
                runOnUiThread {
                    matn.text = natija.ifEmpty { "(hеç narsa eşitilmadi)" }
                    yoz("Ovoz %.1f s -> %.2f s (%.1f marta tez), %d oqim, xotira: %s\n  %s"
                        .format(Locale.US, uzunlik, vaqt, uzunlik / vaqt, OQIM, xotira(), natija))
                    tayyor()
                }
            } catch (e: Throwable) {
                runOnUiThread {
                    holat.text = "Xato: $e"
                    tayyor(false)
                }
            }
        }
    }

    private fun tayyor(holatYoz: Boolean = true) {
        yozyapti = false
        yozBtn.text = "Gapiriş"
        yozBtn.isEnabled = true
        tezlikBtn.isEnabled = oxirgi != null
        if (holatYoz) holat.text = "Tayyor."
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    @SuppressLint("MissingPermission")
    private fun yozibOl(): ShortArray {
        val eng = AudioRecord.getMinBufferSize(Matn.SR, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val rec = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION, Matn.SR,
            AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(eng, Matn.SR),
        )
        try {
            check(rec.state == AudioRecord.STATE_INITIALIZED) { "mikrofon oçilmadi" }
            val hammasi = ShortArray(Matn.SR * MAX_SONIYA)
            var n = 0
            rec.startRecording()
            while (yozyapti && n < hammasi.size) {
                val k = rec.read(hammasi, n, minOf(1600, hammasi.size - n))
                check(k >= 0) { "mikrofon xatosi $k" }
                n += k
            }
            rec.stop()
            return hammasi.copyOf(n)
        } finally {
            rec.release()
        }
    }

    private fun tezlik() {
        val x = oxirgi ?: return
        val d = dir ?: return
        yozBtn.isEnabled = false
        tezlikBtn.isEnabled = false
        holat.text = "Ölçayapti…"
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        işçi.execute {
            try {
                // Xotira ikki barobar bölmasligi uçun avvalgi nusxa yopiladi
                stt?.close()
                stt = null
                val uzunlik = x.size.toDouble() / Matn.SR
                for (oqim in listOf(1, 2, 4)) {
                    var t = SystemClock.elapsedRealtime()
                    OvozStt(d, oqim).use { m ->
                        val yuklaş = soniya(t)
                        t = SystemClock.elapsedRealtime()
                        m.matn(x)
                        val vaqt = (SystemClock.elapsedRealtime() - t) / 1000.0
                        val qator = "%d oqim: yuklaş %s s, ovoz %.1f s -> %.2f s (%.1f marta tez)"
                            .format(Locale.US, oqim, yuklaş, uzunlik, vaqt, uzunlik / vaqt)
                        runOnUiThread { yoz(qator) }
                    }
                }
                stt = OvozStt(d, OQIM)
                runOnUiThread { tayyor() }
            } catch (e: Throwable) {
                runOnUiThread { holat.text = "Xato: $e" }
            }
        }
    }

    private fun yoz(qator: String) {
        jurnal.append(qator).append('\n')
        ölçov.text = jurnal
    }

    private fun soniya(boşi: Long) = String.format(Locale.US, "%.1f", (SystemClock.elapsedRealtime() - boşi) / 1000.0)

    /** Jarayonning hozirgi va eng yuqori fizik xotirasi. */
    private fun xotira(): String {
        val q = File("/proc/self/status").readLines()
        fun mb(kalit: String) = q.firstOrNull { it.startsWith(kalit) }
            ?.filter { it.isDigit() }?.toLongOrNull()?.div(1024)
        return "${mb("VmRSS:")} MB (eng yuqori ${mb("VmHWM:")} MB)"
    }

    private fun hisobot(): String {
        val m = ActivityManager.MemoryInfo()
        getSystemService(ActivityManager::class.java).getMemoryInfo(m)
        return "${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}, " +
            "RAM ${m.totalMem / (1024 * 1024)} MB, ${Runtime.getRuntime().availableProcessors()} yadro\n$jurnal"
    }

    override fun onStop() {
        yozyapti = false
        super.onStop()
    }

    override fun onDestroy() {
        işçi.execute { stt?.close() }
        işçi.shutdown()
        super.onDestroy()
    }

    private companion object {
        const val OQIM = 4
        const val MAX_SONIYA = 120
    }
}
