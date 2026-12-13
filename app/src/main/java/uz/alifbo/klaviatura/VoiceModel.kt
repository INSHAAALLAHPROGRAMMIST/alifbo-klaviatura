package uz.alifbo.klaviatura

import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/**
 * Ovozli kiritiş modeli: APK içida kelmaydi (235 MB), foydalanuvçi faylni özi tanlaydi.
 * Faqat quyidagi aniq fayllar (SHA-256 böyiça) qabul qilinadi.
 */
object VoiceModel {
    /** Ovoz STT v1 220M (huggingface.co/ali10x/ovoz-stt-v1-220m), int8 ONNX. */
    val FILES: Map<String, String> = mapOf(
        "features.onnx" to "fe71ae019464c489959362abd8212cb99b2f4fb64fd013c25ce01c1ac56bec45",
        "ctc.int8.onnx" to "5b655fbea48b2bd7179baa28cca8bff76572d347d38b2ea194e595fda5d537f4",
        "tokens.json" to "5d1556216349acc3740be43200329f1cb18a9b0a157263b5bfd6db82ec8e7e0c",
    )

    fun dir(filesDir: File): File = File(filesDir, "voice")

    fun isInstalled(filesDir: File, files: Map<String, String> = FILES): Boolean =
        files.keys.all { File(dir(filesDir), it).isFile }

    fun delete(filesDir: File) {
        dir(filesDir).deleteRecursively()
    }

    /**
     * Tanlangan fayllardan (zip yoki alohida fayllar) model fayllarini ajratib oladi.
     * Papka nomlari hisobga olinmaydi, notanış fayllar taşlab ketiladi, xeşi mos kelmagani yozilmaydi.
     * Qaytadi: hali yetişmayotgan fayllar nomi (böş bölsa — model tayyor).
     */
    fun import(
        filesDir: File,
        sources: List<Pair<String, () -> InputStream>>,
        files: Map<String, String> = FILES,
    ): List<String> {
        val dir = dir(filesDir).apply { mkdirs() }
        for ((name, open) in sources) {
            open().use { input ->
                if (name.endsWith(".zip", ignoreCase = true)) {
                    val zip = ZipInputStream(input.buffered(1 shl 16))
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        val base = entry.name.substringAfterLast('/')
                        if (!entry.isDirectory && base in files) save(dir, base, zip, files.getValue(base))
                    }
                } else if (name in files) {
                    save(dir, name, input, files.getValue(name))
                }
            }
        }
        return files.keys.filterNot { File(dir, it).isFile }
    }

    private fun save(dir: File, name: String, input: InputStream, sha256: String) {
        val tmp = File(dir, "$name.tmp")
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            tmp.outputStream().use { out ->
                val buf = ByteArray(1 shl 16)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    digest.update(buf, 0, n)
                    out.write(buf, 0, n)
                }
            }
            val got = digest.digest().joinToString("") { "%02x".format(it) }
            if (got == sha256) {
                val target = File(dir, name)
                target.delete()
                check(tmp.renameTo(target)) { "$name saqlanmadi" }
            }
        } finally {
            tmp.delete()
        }
    }
}
