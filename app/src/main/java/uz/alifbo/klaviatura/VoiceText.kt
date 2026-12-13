package uz.alifbo.klaviatura

/** Ovozli kiritişning Android'ga bog'liq bölmagan qismi: böliş, CTC natijasi, matnni qöyiş. */
object VoiceText {
    const val SR = 16000

    /** [maxS] soniyadan uzun yozuvni [minS]..[maxS] orasidagi eng jim joyidan keşadi. */
    fun chunks(x: ShortArray, maxS: Int = 25, minS: Int = 12): List<ShortArray> {
        val step = SR / 10
        val out = ArrayList<ShortArray>()
        var from = 0
        while (x.size - from > maxS * SR) {
            var best = from + minS * SR
            var bestLoud = Long.MAX_VALUE
            var i = from + minS * SR
            while (i < from + maxS * SR - 3 * step) {
                var loud = 0L
                for (j in i until i + 3 * step) loud += kotlin.math.abs(x[j].toInt())
                if (loud < bestLoud) {
                    bestLoud = loud
                    best = i
                }
                i += step
            }
            val cut = best + 3 * step / 2
            out.add(x.copyOfRange(from, cut))
            from = cut
        }
        out.add(x.copyOfRange(from, x.size))
        return out
    }

    /** Oçko'z CTC: har qadamdagi eng katta ball; takrorlar birlaştiriladi, böş belgi (oxirgisi) taşlanadi. */
    fun ctc(scores: FloatArray, steps: Int, width: Int, tokens: List<String>): String {
        val sb = StringBuilder()
        var prev = -1
        for (t in 0 until steps) {
            var best = 0
            for (k in 1 until width) if (scores[t * width + k] > scores[t * width + best]) best = k
            if (best != prev && best < tokens.size) sb.append(tokens[best])
            prev = best
        }
        return sb.toString().trim()
    }

    /** Model matni (eski lotin) -> klaviatura tiliga mos yozuv: yangi alifbo yoki özbek kirill. */
    fun script(raw: String, lang: Lang): String {
        val new = UzScript.oldToNew(raw)
        return if (lang == Lang.UZC) UzScript.latinToCyrillic(new) else new
    }

    /** Kursor oldida söz yoki tiniş belgisi bölsa, aytilgan matn probel bilan qöşiladi. */
    fun withSpace(before: CharSequence?, text: String): String {
        val last = before?.lastOrNull() ?: return text
        val joined = last.isWhitespace() || last in "([{«\"-/@#" || text.firstOrNull()?.let { it in ".,!?;:…)" } == true
        return if (joined) text else " $text"
    }
}
