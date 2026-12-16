package uz.alifbo.klaviatura

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class VoiceTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun sha(s: String) =
        MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }

    private val files by lazy { mapOf("a.onnx" to sha("AAA"), "tokens.json" to sha("TTT")) }

    private fun source(name: String, bytes: ByteArray): Pair<String, () -> InputStream> =
        name to { ByteArrayInputStream(bytes) }

    private fun zip(vararg entries: Pair<String, String>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z ->
            for ((name, text) in entries) {
                z.putNextEntry(ZipEntry(name))
                z.write(text.toByteArray())
                z.closeEntry()
            }
        }
        return out.toByteArray()
    }

    @Test
    fun zipdanIkkalaFaylOlinadi() {
        val dir = tmp.newFolder()
        val bytes = zip("papka/a.onnx" to "AAA", "tokens.json" to "TTT", "../yot.txt" to "x")
        assertEquals(emptyList<String>(), VoiceModel.import(dir, listOf(source("model.zip", bytes)), files))
        assertTrue(VoiceModel.isInstalled(dir, files))
        assertEquals(setOf("a.onnx", "tokens.json"), VoiceModel.dir(dir).list()!!.toSet())
        assertFalse(File(dir, "yot.txt").exists())
    }

    @Test
    fun xeshiMosKelmaganFaylQabulQilinmaydi() {
        val dir = tmp.newFolder()
        val missing = VoiceModel.import(
            dir,
            listOf(source("a.onnx", "BOŞQA".toByteArray()), source("tokens.json", "TTT".toByteArray())),
            files,
        )
        assertEquals(listOf("a.onnx"), missing)
        assertFalse(VoiceModel.isInstalled(dir, files))
        assertEquals(listOf("tokens.json"), VoiceModel.dir(dir).list()!!.toList())
    }

    @Test
    fun ilovadagiModelBirMartaYoyiladiVaOchirilgachQaytmaydi() {
        val dir = tmp.newFolder()
        val bytes = zip("a.onnx" to "AAA", "tokens.json" to "TTT")
        val bundled = { ByteArrayInputStream(bytes) as InputStream }
        assertFalse(VoiceModel.unpackBundled(dir, null, files))
        assertTrue(VoiceModel.unpackBundled(dir, bundled, files))
        assertFalse(VoiceModel.unpackBundled(dir, bundled, files))
        VoiceModel.delete(dir)
        assertFalse(VoiceModel.unpackBundled(dir, bundled, files))
        VoiceModel.allowRestore(dir)
        assertTrue(VoiceModel.unpackBundled(dir, bundled, files))
    }

    @Test
    fun ctcTakrorVaBoshBelgi() {
        val path = listOf(0, 0, 2, 0, 1, 1)
        val scores = FloatArray(path.size * 3)
        path.forEachIndexed { t, k -> scores[t * 3 + k] = 1f }
        assertEquals("aab", VoiceText.ctc(scores, path.size, 3, listOf("a", "b")))
    }

    @Test
    fun uzunYozuvJimJoyidanKesiladi() {
        val x = ShortArray(VoiceText.SR * 40) { 1000 }
        for (i in VoiceText.SR * 20 until VoiceText.SR * 20 + VoiceText.SR / 2) x[i] = 0
        val parts = VoiceText.chunks(x)
        assertEquals(2, parts.size)
        assertEquals(x.size, parts.sumOf { it.size })
        assertTrue(parts[0].size in VoiceText.SR * 20..VoiceText.SR * 20 + VoiceText.SR / 2)
    }

    @Test
    fun yozuvKlaviaturaTiligaMos() {
        assertEquals("Şoşilmang, öylab köring.", VoiceText.script("Shoshilmang, oʻylab koʻring.", Lang.UZ))
        assertEquals("maʼlumot", VoiceText.script("ma’lumot", Lang.EN))
        assertEquals("салом", VoiceText.script("salom", Lang.UZC))
    }

    @Test
    fun probelKerakBolgandaQoshiladi() {
        assertEquals("Salom", VoiceText.withSpace(null, "Salom"))
        assertEquals("Salom", VoiceText.withSpace("", "Salom"))
        assertEquals("Salom", VoiceText.withSpace("dedi: ", "Salom"))
        assertEquals(" Salom", VoiceText.withSpace("Dedi:", "Salom"))
        assertEquals("Salom", VoiceText.withSpace("(", "Salom"))
    }
}
