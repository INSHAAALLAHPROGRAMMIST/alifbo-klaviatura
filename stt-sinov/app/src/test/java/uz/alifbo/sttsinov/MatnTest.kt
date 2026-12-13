package uz.alifbo.sttsinov

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MatnTest {
    @Test
    fun yangiAlifboga() {
        assertEquals("Şoşilmang, avval öylab köring.", Matn.yangiAlifbo("Shoshilmang, avval oʻylab koʻring."))
        assertEquals("Çoğ maʼlumot", Matn.yangiAlifbo("Chog’ ma’lumot"))
    }

    @Test
    fun ctcTakrorVaBöşBelgi() {
        val belgilar = listOf("a", "b")
        // qadamlar: a a _ a b b  ->  "aab"
        val yol = listOf(0, 0, 2, 0, 1, 1)
        val ball = FloatArray(yol.size * 3)
        yol.forEachIndexed { t, k -> ball[t * 3 + k] = 1f }
        assertEquals("aab", Matn.ctc(ball, yol.size, 3, belgilar))
    }

    @Test
    fun uzunYozuvJimJoyidanKesiladi() {
        val x = ShortArray(Matn.SR * 40) { 1000 }
        // 20-soniyada yarim soniyalik jimlik
        for (i in Matn.SR * 20 until Matn.SR * 20 + Matn.SR / 2) x[i] = 0
        val b = Matn.bölaklar(x)
        assertEquals(2, b.size)
        assertEquals(x.size, b.sumOf { it.size })
        assertTrue(b[0].size in Matn.SR * 20..Matn.SR * 20 + Matn.SR / 2)
    }

    @Test
    fun qisqaYozuvKesilmaydi() {
        assertEquals(1, Matn.bölaklar(ShortArray(Matn.SR * 25)).size)
    }
}
