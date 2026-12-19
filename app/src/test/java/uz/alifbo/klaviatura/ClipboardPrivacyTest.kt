package uz.alifbo.klaviatura

import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Buferning maxfiylik qoidalari: kodlar va kartalar saqlanmaydi, qadalmagan nusxalar muddatdan keyin öçadi. */
class ClipboardPrivacyTest {

    private val hour = 3_600_000L

    @Test
    fun tasdiqKodlariMaxfiyDeb_taniladi() {
        for (s in listOf("482913", "4829", "48291357", "482 913", "482-913", "4829 1357", " 123456\n")) {
            assertTrue(s, ClipGuard.looksSecret(s))
        }
    }

    @Test
    fun oddiyMatnVaBoshqaRaqamlarMaxfiyEmas() {
        for (s in listOf(
            "123", "123456789", "12 3456", "kod 482913", "Kodingiz: 482913", "2024-12-25",
            "+998901234567", "salom", "",
        )) {
            assertFalse(s, ClipGuard.looksSecret(s))
        }
    }

    @Test
    fun kartaRaqamiLuhnBilanTaniladi() {
        for (s in listOf("4111111111111111", "4111 1111 1111 1111", "4111-1111-1111-1111", "5555555555554444", "378282246310005")) {
            assertTrue(s, ClipGuard.isCardNumber(s))
            assertTrue(s, ClipGuard.looksSecret(s))
        }
        // Luhn'dan ötmaydi, uzunligi mos emas, yoki raqamdan boşqa belgi bor
        for (s in listOf("4111111111111112", "411111111111", "41111111111111111111", "4111 1111 1111 111a")) {
            assertFalse(s, ClipGuard.isCardNumber(s))
        }
    }

    @Test
    fun kodVaKartaTarixgaQoshilmaydi() {
        val s = ClipboardStore()
        assertFalse(s.add("482913", 1000))
        assertFalse(s.add("4111 1111 1111 1111", 2000))
        assertEquals(0, s.size)
        assertTrue(s.add("salom dunyo", 3000))
        assertEquals(1, s.size)
    }

    @Test
    fun muddatiOtganQadalmaganlarOchadi_qadalganlarQoladi() {
        val s = ClipboardStore()
        s.add("eski", 1000)
        s.add("eski qadalgan", 2000)
        s.togglePin("eski qadalgan")
        s.add("yangi", 5 * hour)
        s.markSaved()

        val now = 6 * hour
        assertTrue(s.sweep(now, 2 * hour))
        assertTrue(s.dirty)
        assertEquals(listOf("eski qadalgan", "yangi"), s.sorted().map { it.text })

        // qayta süpirilsa o'zgarmaydi
        s.markSaved()
        assertFalse(s.sweep(now, 2 * hour))
        assertFalse(s.dirty)
    }

    @Test
    fun faylDaginEskiKodlarSupiriladi_qadalganiQoladi() {
        val enc = Base64.getEncoder()
        fun line(time: Long, pinned: Int, text: String) =
            "$time\t$pinned\t" + enc.encodeToString(text.toByteArray(Charsets.UTF_8))
        val file = listOf(
            line(1000, 0, "482913"),
            line(2000, 1, "123456"),
            line(3000, 0, "oddiy matn"),
        ).joinToString("\n")
        val s = ClipboardStore.parse(file)
        assertEquals(3, s.size)
        assertTrue(s.sweep(4000, 24 * hour))
        assertEquals(listOf("123456", "oddiy matn"), s.sorted().map { it.text })
    }
}
