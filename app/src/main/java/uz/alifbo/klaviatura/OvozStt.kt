package uz.alifbo.klaviatura

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import org.json.JSONArray
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Ovoz STT v1 220M: features.onnx -> ctc.int8.onnx -> oçko'z CTC. Faqat telefonning özida işlaydi. */
class OvozStt(dir: File, threads: Int = 4) : AutoCloseable {
    private val env = OrtEnvironment.getEnvironment()
    private val options = OrtSession.SessionOptions().apply { setIntraOpNumThreads(threads) }
    private val features = env.createSession(File(dir, "features.onnx").path, options)
    private val ctc = env.createSession(File(dir, "ctc.int8.onnx").path, options)
    private val tokens: List<String> = JSONArray(File(dir, "tokens.json").readText()).let { a ->
        List(a.length()) { a.getString(it) }
    }

    /** 16 kHz mono yozuv -> matn (model imlosida: oʻ gʻ sh ch). */
    fun text(x: ShortArray): String =
        VoiceText.chunks(x).map { one(it) }.filter { it.isNotEmpty() }.joinToString(" ")

    private fun one(x: ShortArray): String {
        if (x.size < VoiceText.SR / 5) return ""
        val buf = ByteBuffer.allocateDirect(x.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        for (s in x) buf.put(s / 32768f)
        buf.rewind()
        OnnxTensor.createTensor(env, buf, longArrayOf(1, x.size.toLong())).use { audio ->
            features.run(mapOf("audio" to audio)).use { f ->
                val input = mapOf("features" to f.get(0) as OnnxTensor, "feature_lengths" to f.get(1) as OnnxTensor)
                ctc.run(input).use { r ->
                    val out = r.get(0) as OnnxTensor
                    val shape = out.info.shape
                    val scores = FloatArray((shape[1] * shape[2]).toInt())
                    out.floatBuffer.get(scores)
                    val steps = when (val v = r.get(1).value) {
                        is LongArray -> v[0].toInt()
                        is IntArray -> v[0]
                        else -> shape[1].toInt()
                    }
                    return VoiceText.ctc(scores, steps, shape[2].toInt(), tokens)
                }
            }
        }
    }

    override fun close() {
        features.close()
        ctc.close()
        options.close()
    }
}
