package uz.alifbo.klaviatura

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Tarmoqsiz yozuv almashtirish: kirill ⇄ yangi alifbo, eski lotin -> yangi alifbo. */
class TranslatorTest {

    @Test
    fun kirilldanYangiAlifboga() {
        assertEquals("Qalaysiz, örtoq", Translator.offline("Қалайсиз, ўртоқ", "uz"))
        assertEquals("Salom", Translator.offline("Салом", "uz"))
    }

    @Test
    fun eskiLotindanYangiAlifboga() {
        assertEquals("Özbek tilida öqing", Translator.offline("O'zbek tilida o'qing", "uz"))
        // oʻ gʻ belgisi yo'q matnda ham sh, ch almashadi (masalan, buferdan qo'yilgan matn)
        assertEquals("Toşkent şahri", Translator.offline("Toshkent shahri", "uz"))
        assertEquals("Çoy iç", Translator.offline("Choy ich", "uz"))
    }

    @Test
    fun lotindanKirillga() {
        assertEquals("Бугун ҳаво яхши", Translator.offline("Bugun havo yaxşi", "uzc"))
        assertEquals("Ўзбекистон", Translator.offline("Oʻzbekiston", "uzc"))
    }

    @Test
    fun allaqachonShuYozuvdaBolsaOzgarmaydi() {
        assertEquals("Ўзбек", Translator.offline("Ўзбек", "uzc"))
        assertEquals("Özbek şahri", Translator.offline("Özbek şahri", "uz"))
    }

    @Test
    fun maqsadlar() {
        assertNull(Translator.offline("Салом", Translator.APP))
        assertEquals("uz", Translator.knownTarget("en"))
        assertEquals("UZ", Translator.shortName("en"))
        assertEquals("↗", Translator.shortName(Translator.APP))
    }
}
