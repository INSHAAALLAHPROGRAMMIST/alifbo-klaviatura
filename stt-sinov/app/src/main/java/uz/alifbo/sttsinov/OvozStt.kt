package uz.alifbo.sttsinov

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import org.json.JSONArray
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Ovoz STT v1 220M (int8 ONNX): features.onnx -> ctc.int8.onnx -> ochko'z CTC. */
class OvozStt(dir: File, oqimlar: Int) : AutoCloseable {
    private val env = OrtEnvironment.getEnvironment()
    private val opts = OrtSession.SessionOptions().apply { setIntraOpNumThreads(oqimlar) }
    private val features = env.createSession(File(dir, "features.onnx").path, opts)
    private val ctc = env.createSession(File(dir, "ctc.int8.onnx").path, opts)
    private val belgilar: List<String> = JSONArray(File(dir, "tokens.json").readText()).let { a ->
        List(a.length()) { a.getString(it) }
    }

    /** 16 kHz mono yozuv -> matn (model imlosida: oʻ gʻ sh ch). */
    fun matn(x: ShortArray): String =
        Matn.bölaklar(x).map { bitta(it) }.filter { it.isNotEmpty() }.joinToString(" ")

    private fun bitta(x: ShortArray): String {
        if (x.size < Matn.SR / 10) return ""
        val buf = ByteBuffer.allocateDirect(x.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        for (s in x) buf.put(s / 32768f)
        buf.rewind()
        OnnxTensor.createTensor(env, buf, longArrayOf(1, x.size.toLong())).use { audio ->
            features.run(mapOf("audio" to audio)).use { f ->
                val kirish = mapOf("features" to f.get(0) as OnnxTensor, "feature_lengths" to f.get(1) as OnnxTensor)
                ctc.run(kirish).use { r ->
                    val ball = r.get(0) as OnnxTensor
                    val şakl = ball.info.shape
                    val massiv = FloatArray((şakl[1] * şakl[2]).toInt())
                    ball.floatBuffer.get(massiv)
                    val uzunlik = when (val v = r.get(1).value) {
                        is LongArray -> v[0].toInt()
                        is IntArray -> v[0]
                        else -> şakl[1].toInt()
                    }
                    return Matn.ctc(massiv, uzunlik, şakl[2].toInt(), belgilar)
                }
            }
        }
    }

    override fun close() {
        features.close()
        ctc.close()
        opts.close()
    }

    companion object {
        private val FAYLLAR = listOf("features.onnx", "ctc.int8.onnx", "tokens.json")

        /** Model fayllarini birinçi işga tuşişda APK içidan telefon xotirasiga köçiradi. */
        fun tayyorla(ctx: Context): File {
            val dir = File(ctx.filesDir, "model").apply { mkdirs() }
            for (nom in FAYLLAR) {
                val fayl = File(dir, nom)
                if (fayl.exists()) continue
                val vaqtinça = File(dir, "$nom.tmp")
                ctx.assets.open("model/$nom").use { kir -> vaqtinça.outputStream().use { kir.copyTo(it, 1 shl 20) } }
                check(vaqtinça.renameTo(fayl)) { "$nom köçirilmadi" }
            }
            return dir
        }
    }
}
