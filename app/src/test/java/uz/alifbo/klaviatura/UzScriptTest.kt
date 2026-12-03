package uz.alifbo.klaviatura

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UzScriptTest {

    @Test
    fun yangidanEskiga_tarjimaXizmatiUchun() {
        assertEquals("Oʻzbekiston — goʻzal oʻlka", UzScript.newToOld("Özbekiston — gözal ölka"))
        assertEquals("Shahar, choy, togʻ", UzScript.newToOld("Şahar, çoy, toğ"))
        assertEquals("TOSHKENT SHAHRI", UzScript.newToOld("TOŞKENT ŞAHRI"))
        assertEquals("maʼno", UzScript.newToOld("maʼno"))
    }

    @Test
    fun eskidanYangiga_natijaUchun() {
        assertEquals("Özbekiston — gözal ölka", UzScript.oldToNew("Oʻzbekiston — goʻzal oʻlka"))
        assertEquals("Özbekiston", UzScript.oldToNew("O'zbekiston"))
        assertEquals("Şahar çoy toğ boğda", UzScript.oldToNew("Shahar choy tog' bog'da"))
        assertEquals("maʼno", UzScript.oldToNew("ma'no"))
        assertEquals("ŞAHAR", UzScript.oldToNew("SHAHAR"))
    }

    @Test
    fun soZOxiridagiTog_qoShtirnoqEmas() {
        assertEquals("Baland toğ.", UzScript.oldToNew("Baland tog'."))
        // "o" dan keyingi yopuvchi qo'shtirnoq ö ga aylanmaydi
        assertEquals("‘kino’ yaxşi", UzScript.oldToNew("‘kino’ yaxshi"))
    }

    @Test
    fun kirilldanLotinga() {
        assertEquals("Oʻzbekiston", UzScript.cyrillicToOldLatin("Ўзбекистон"))
        assertEquals("yer yuzi", UzScript.cyrillicToOldLatin("ер юзи"))
        assertEquals("sheʼr", UzScript.cyrillicToOldLatin("шеър"))
        assertEquals("gʻisht", UzScript.cyrillicToOldLatin("ғишт"))
    }

    @Test
    fun lotindanKirillga() {
        assertEquals("Ўзбекистон", UzScript.latinToCyrillic("Özbekiston"))
        assertEquals("яхши ғишт", UzScript.latinToCyrillic("yaxşi ğişt"))
        assertEquals("эртага", UzScript.latinToCyrillic("ertaga"))
    }

    @Test
    fun yozuvniAniqlash() {
        assertTrue(UzScript.looksNewUzbek("Bugun havo yaxşi"))
        assertFalse(UzScript.looksNewUzbek("Bugün hava çok güzel"))
        assertFalse(UzScript.looksNewUzbek("Hello world"))
        assertTrue(UzScript.hasUzbekCyrillic("Қалайсиз"))
        assertFalse(UzScript.hasUzbekCyrillic("Как дела"))
        assertTrue(UzScript.isMostlyCyrillic("Как дела"))
    }

    @Test
    fun kirilldanYangiAlifboga() {
        assertEquals("Özbekiston Respublikasi", UzScript.cyrillicToNew("Ўзбекистон Республикаси"))
        assertEquals("Şahar, çoy, toğ", UzScript.cyrillicToNew("Шаҳар, чой, тоғ"))
        assertEquals("TOŞKENT ŞAHRI", UzScript.cyrillicToNew("ТОШКЕНТ ШАҲРИ"))
        assertEquals("maʼno", UzScript.cyrillicToNew("маъно"))
        assertEquals("Yorqin Yer yuzi", UzScript.cyrillicToNew("Ёрқин Ер юзи"))
        assertEquals("FAMILIYA", UzScript.cyrillicToNew("ФАМИЛИЯ"))
        assertEquals("ŞEʼR", UzScript.cyrillicToNew("ШЕЪР"))
        assertEquals("borşç", UzScript.cyrillicToNew("борщ"))
        // eski imloda ç ş ö ğ yöq
        assertEquals("Shahar choʻl gʻisht", UzScript.cyrillicToOldLatin("Шаҳар чўл ғишт"))
    }

    @Test
    fun hammasiniYangiAlifboga() {
        assertEquals("Özbekiston gözal şahar", UzScript.toNew("O'zbekiston go'zal shahar", true))
        // kirill bilan aralash lotin qismi (brend nomi) özgarmaydi
        assertEquals("Özbek tili, Samsung", UzScript.toNew("Ўзбек tili, Samsung", false))
        // s+h yangi alifboda sh yoziladi: ajratuvchi apostrof tushadi
        assertEquals("Ishoq", UzScript.toNew("Is'hoq", true))
        assertEquals("maʼno", UzScript.toNew("ma'no", true))
        // yangi alifboda yozilgan matnda sh — s+h bölib qoladi
        assertEquals("Ishoq", UzScript.toNew("Ishoq", false))
    }

    @Test
    fun hammasiniKirillga() {
        assertEquals("Ўзбекистон гўзал", UzScript.toCyrillic("Özbekiston gözal", false))
        assertEquals("Шаҳар, чой, тоғ", UzScript.toCyrillic("Shahar, choy, tog'", true))
        assertEquals("маъно", UzScript.toCyrillic("ma'no", false))
        assertEquals("Яхши эртага", UzScript.toCyrillic("Yaxşi ertaga", false))
        // kirill qismi özgarmaydi
        assertEquals("Ўзбек Салом", UzScript.toCyrillic("Ўзбек Салом", false))
    }

    @Test
    fun ozbekchaYozuvniAniqlash() {
        assertEquals(UzScript.Kind.CYRILLIC, UzScript.detect("Қалайсиз", Lang.EN, false))
        assertEquals(UzScript.Kind.NEW, UzScript.detect("Bugun havo yaxşi", Lang.EN, true))
        assertEquals(UzScript.Kind.OLD, UzScript.detect("O'zbekiston", Lang.EN, true))
        assertEquals(UzScript.Kind.CYRILLIC, UzScript.detect("Салом дунё", Lang.UZC, false))
        // inglizcha klaviaturada yozilgan "g'day" özbekcha emas
        assertNull(UzScript.detect("g'day mate", Lang.EN, false))
        // buferdan kelgan belgisiz matn: tilini xizmat aniqlaydi
        assertNull(UzScript.detect("Hello world", Lang.UZ, true))
        assertNull(UzScript.detect("Привет мир", Lang.EN, true))
        // özbek klaviaturasida qöldan yozilgan matn özbekcha deb olinadi
        assertEquals(UzScript.Kind.NEW, UzScript.detect("Salom", Lang.UZ, false))
    }
}
