package uz.alifbo.sttsinov

/** Android'ga bog'liq bölmagan qism: yozuvni böliş, CTC natijasini matnga aylantiriş, yangi alifbo. */
object Matn {
    const val SR = 16000

    /** [maxS] soniyadan uzun yozuvni [minS]..[maxS] orasidagi eng jim joyidan keşadi. */
    fun bölaklar(x: ShortArray, maxS: Int = 25, minS: Int = 12): List<ShortArray> {
        val qadam = SR / 10
        val natija = ArrayList<ShortArray>()
        var bas = 0
        while (x.size - bas > maxS * SR) {
            var eng = bas + minS * SR
            var engKuç = Long.MAX_VALUE
            var i = bas + minS * SR
            while (i < bas + maxS * SR - 3 * qadam) {
                var kuç = 0L
                for (j in i until i + 3 * qadam) kuç += kotlin.math.abs(x[j].toInt())
                if (kuç < engKuç) {
                    engKuç = kuç
                    eng = i
                }
                i += qadam
            }
            val kes = eng + 3 * qadam / 2
            natija.add(x.copyOfRange(bas, kes))
            bas = kes
        }
        natija.add(x.copyOfRange(bas, x.size))
        return natija
    }

    /** Ochko'z CTC: har qadamdagi eng katta ball, takrorlar birlaştiriladi, bö'ş belgi (oxirgisi) taşlanadi. */
    fun ctc(ball: FloatArray, qadamlar: Int, eni: Int, belgilar: List<String>): String {
        val sb = StringBuilder()
        var oldingi = -1
        for (t in 0 until qadamlar) {
            var eng = 0
            for (k in 1 until eni) if (ball[t * eni + k] > ball[t * eni + eng]) eng = k
            if (eng != oldingi && eng < belgilar.size) sb.append(belgilar[eng])
            oldingi = eng
        }
        return sb.toString().trim()
    }

    private const val APOS = "'‘’ʻʼ`´"

    /** Model çiqişi (oʻ gʻ sh ch) -> yangi alifbo (ö ğ ş ç); söz içidagi apostrof -> tutuq belgisi. */
    fun yangiAlifbo(s: String): String {
        val sb = StringBuilder(s.length)
        var i = 0
        while (i < s.length) {
            val c = s[i]
            val n = s.getOrElse(i + 1) { ' ' }
            val juft = when {
                c == 'o' && n in APOS -> 'ö'
                c == 'O' && n in APOS -> 'Ö'
                c == 'g' && n in APOS -> 'ğ'
                c == 'G' && n in APOS -> 'Ğ'
                c == 's' && (n == 'h' || n == 'H') -> 'ş'
                c == 'S' && (n == 'h' || n == 'H') -> 'Ş'
                c == 'c' && (n == 'h' || n == 'H') -> 'ç'
                c == 'C' && (n == 'h' || n == 'H') -> 'Ç'
                else -> null
            }
            if (juft != null) {
                sb.append(juft)
                i += 2
                continue
            }
            if (c in APOS && i > 0 && s[i - 1].isLetter() && n.isLetter()) sb.append('ʼ') else sb.append(c)
            i++
        }
        return sb.toString()
    }
}
