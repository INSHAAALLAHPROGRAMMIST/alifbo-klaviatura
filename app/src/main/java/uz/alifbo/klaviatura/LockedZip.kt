package uz.alifbo.klaviatura

import java.io.ByteArrayOutputStream
import java.util.zip.CRC32
import java.util.zip.DataFormatException
import java.util.zip.Inflater
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Parolli zip arxivni öqiş: Android'ning özi bunday arxivni oça olmaydi.
 * Ikki tur qöllanadi: AES (WinZip, 128/192/256) va eski ZipCrypto. Fayl faqat xotirada oçiladi.
 */
class LockedZip(private val data: ByteArray) {
    class WrongPassword : Exception("Arxiv paroli notöğri")
    class Broken(why: String) : Exception(why)

    class Entry internal constructor(
        val name: String,
        internal val flags: Int,
        internal val method: Int,
        internal val time: Int,
        internal val crc: Long,
        internal val packed: Int,
        internal val size: Int,
        internal val offset: Int,
        internal val aesStrength: Int,
        internal val realMethod: Int,
    ) {
        val locked: Boolean get() = flags and 1 != 0
        val folder: Boolean get() = name.endsWith("/")
    }

    val entries: List<Entry> = try {
        directory()
    } catch (e: IndexOutOfBoundsException) {
        throw Broken("Arxiv çala yoki buzuq")
    }

    private fun u8(p: Int) = data[p].toInt() and 0xFF
    private fun u16(p: Int) = u8(p) or (u8(p + 1) shl 8)
    private fun u32(p: Int) = u16(p).toLong() or (u16(p + 2).toLong() shl 16)
    private fun u64(p: Int) = u32(p) or (u32(p + 4) shl 32)

    private fun inFile(v: Long): Int = if (v in 0..data.size.toLong()) v.toInt() else throw Broken("Arxiv çala yoki buzuq")

    private fun directory(): List<Entry> {
        var end = data.size - 22
        while (end >= 0 && u32(end) != 0x06054b50L) end--
        if (end < 0) throw Broken("Arxiv çala yoki buzuq")
        var p = inFile(u32(end + 16))
        val out = ArrayList<Entry>()
        repeat(u16(end + 10)) {
            if (u32(p) != 0x02014b50L) throw Broken("Arxiv çala yoki buzuq")
            val method = u16(p + 10)
            var packed = u32(p + 20)
            var size = u32(p + 24)
            var offset = u32(p + 42)
            val nameLen = u16(p + 28)
            val extraEnd = p + 46 + nameLen + u16(p + 30)
            var strength = 0
            var real = method
            var x = p + 46 + nameLen
            while (x + 4 <= extraEnd) {
                val id = u16(x)
                var b = x + 4
                if (id == 0x9901) {
                    strength = u8(b + 4)
                    real = u16(b + 5)
                } else if (id == 1) { // zip64: faqat sığmagan qiymatlar şu tartibda keladi
                    if (size == MAX32) { size = u64(b); b += 8 }
                    if (packed == MAX32) { packed = u64(b); b += 8 }
                    if (offset == MAX32) offset = u64(b)
                }
                x += 4 + u16(x + 2)
            }
            if (size !in 0..MAX_SIZE) throw Broken("Arxivdagi fayl juda katta")
            out.add(
                Entry(
                    String(data, p + 46, nameLen, Charsets.UTF_8), u16(p + 8), method, u16(p + 12), u32(p + 16),
                    inFile(packed), size.toInt(), inFile(offset), strength, real,
                ),
            )
            p = extraEnd + u16(p + 32)
        }
        return out
    }

    /** Faylni oçadi. Parol notöğri bölsa [WrongPassword], arxiv buzuq yoki notaniş bölsa [Broken]. */
    fun read(e: Entry, pass: CharArray): ByteArray {
        val secret = String(pass).toByteArray(Charsets.UTF_8)
        try {
            if (u32(e.offset) != 0x04034b50L) throw Broken("Arxiv çala yoki buzuq")
            val start = e.offset + 30 + u16(e.offset + 26) + u16(e.offset + 28)
            val body = data.copyOfRange(start, inFile(start.toLong() + e.packed))
            val aes = e.method == 99
            val plain = when {
                !e.locked -> body
                secret.isEmpty() -> throw WrongPassword()
                aes -> openAes(body, secret, e.aesStrength)
                e.flags and 0x40 != 0 -> throw Broken("Bu turdagi arxiv qöllanmaydi")
                else -> openOld(body, secret, if (e.flags and 8 != 0) e.time shr 8 else (e.crc shr 24).toInt())
            }
            val out = try {
                when (e.realMethod) {
                    0 -> plain
                    8 -> inflate(plain, e.size)
                    else -> throw Broken("Bu turdagi arxiv qöllanmaydi")
                }
            } catch (x: DataFormatException) {
                // eski usulda notöğri parol 256 tadan bir marta birinçi tekşiruvdan ötib ketadi
                throw if (e.locked && !aes) WrongPassword() else Broken("Arxiv çala yoki buzuq")
            }
            // AES'da butunlikni HMAC tekşirib boldi, u yerda CRC odatda nol
            if (!aes && CRC32().apply { update(out) }.value != e.crc) {
                throw if (e.locked) WrongPassword() else Broken("Arxiv çala yoki buzuq")
            }
            return out
        } catch (x: IndexOutOfBoundsException) {
            throw Broken("Arxiv çala yoki buzuq")
        } finally {
            secret.fill(0)
        }
    }

    private fun inflate(packed: ByteArray, size: Int): ByteArray {
        val inf = Inflater(true)
        try {
            inf.setInput(packed)
            val out = ByteArrayOutputStream(size)
            val buf = ByteArray(8192)
            while (!inf.finished()) {
                val n = inf.inflate(buf)
                if (n == 0 && (inf.needsInput() || inf.needsDictionary())) throw DataFormatException()
                out.write(buf, 0, n)
                if (out.size() > size) throw DataFormatException()
            }
            return out.toByteArray()
        } finally {
            inf.end()
        }
    }

    private fun openAes(body: ByteArray, secret: ByteArray, strength: Int): ByteArray {
        if (strength !in 1..3) throw Broken("Bu turdagi arxiv qöllanmaydi")
        val keyLen = 8 + strength * 8
        val saltLen = keyLen / 2
        if (body.size < saltLen + 12) throw Broken("Arxiv çala yoki buzuq")
        val keys = pbkdf2(secret, body.copyOf(saltLen), keyLen * 2 + 2)
        if (keys[keyLen * 2] != body[saltLen] || keys[keyLen * 2 + 1] != body[saltLen + 1]) throw WrongPassword()
        val from = saltLen + 2
        val to = body.size - 10
        val mac = Mac.getInstance("HmacSHA1").apply { init(SecretKeySpec(keys, keyLen, keyLen, "HmacSHA1")) }
        mac.update(body, from, to - from)
        // 65 536 tadan bir notöğri parol yuqoridagi ikki baytdan ötadi, buni faqat şu yer uşlaydi
        if (!mac.doFinal().copyOf(10).contentEquals(body.copyOfRange(to, body.size))) throw WrongPassword()

        // WinZip sanağiçi kiçik baytdan boşlanadi, Java'nikidan farqli: oqim ECB bilan qölda tuziladi
        val out = body.copyOfRange(from, to)
        val blocks = ByteArray((out.size + 15) / 16 * 16)
        for (i in 0 until blocks.size / 16) {
            val n = i + 1
            for (j in 0..3) blocks[i * 16 + j] = (n ushr (8 * j)).toByte()
        }
        val c = Cipher.getInstance("AES/ECB/NoPadding").apply { init(Cipher.ENCRYPT_MODE, SecretKeySpec(keys, 0, keyLen, "AES")) }
        val stream = c.doFinal(blocks)
        for (i in out.indices) out[i] = (out[i].toInt() xor stream[i].toInt()).toByte()
        keys.fill(0)
        return out
    }

    private fun pbkdf2(secret: ByteArray, salt: ByteArray, size: Int): ByteArray {
        val mac = Mac.getInstance("HmacSHA1").apply { init(SecretKeySpec(secret, "HmacSHA1")) }
        val out = ByteArray(size)
        var done = 0
        var block = 1
        while (done < size) {
            var u = mac.doFinal(salt + byteArrayOf((block ushr 24).toByte(), (block ushr 16).toByte(), (block ushr 8).toByte(), block.toByte()))
            val t = u.copyOf()
            repeat(999) {
                u = mac.doFinal(u)
                for (i in t.indices) t[i] = (t[i].toInt() xor u[i].toInt()).toByte()
            }
            val n = minOf(t.size, size - done)
            t.copyInto(out, done, 0, n)
            done += n
            block++
        }
        return out
    }

    private fun openOld(body: ByteArray, secret: ByteArray, check: Int): ByteArray {
        if (body.size < 12) throw Broken("Arxiv çala yoki buzuq")
        var k0 = 0x12345678
        var k1 = 0x23456789
        var k2 = 0x34567890
        fun crc(old: Int, b: Int) = (old ushr 8) xor CRC[(old xor b) and 0xFF]
        fun mix(b: Int) {
            k0 = crc(k0, b)
            k1 = (k1 + (k0 and 0xFF)) * 134775813 + 1
            k2 = crc(k2, k1 ushr 24)
        }
        for (b in secret) mix(b.toInt() and 0xFF)
        val out = ByteArray(body.size - 12)
        for (i in body.indices) {
            val t = (k2 or 2) and 0xFFFF
            val b = (body[i].toInt() xor ((t * (t xor 1)) ushr 8)) and 0xFF
            mix(b)
            if (i == 11 && b != (check and 0xFF)) throw WrongPassword()
            if (i >= 12) out[i - 12] = b.toByte()
        }
        return out
    }

    companion object {
        private const val MAX32 = 0xFFFFFFFFL
        private const val MAX_SIZE = 20L shl 20

        private val CRC = IntArray(256) { n ->
            var c = n
            repeat(8) { c = if (c and 1 != 0) (c ushr 1) xor 0xEDB88320.toInt() else c ushr 1 }
            c
        }

        fun looksLikeZip(data: ByteArray): Boolean =
            data.size > 4 && data[0] == 'P'.code.toByte() && data[1] == 'K'.code.toByte() && data[2] < 9 && data[3] < 9
    }
}
