package uz.alifbo.klaviatura

/**
 * «A文» qatorining maqsadlari. Söz internetga ulanmaydi: o'zbekcha yozuvlar orasida o'tkazish
 * (kirill ⇄ yangi alifbo, eski lotin -> yangi alifbo) telefonning o'zida bajariladi, haqiqiy
 * tarjima uchun esa matn telefondagi tarjima ilovasiga uzatiladi ([TranslateBridge]).
 */
object Translator {
    /** Qatorda bir yo'la yoziladigan eng uzun matn. */
    const val MAX_CHARS = 10_000

    /** Tarjima ilovasiga uzatish maqsadi. */
    const val APP = "app"

    /** Maqsadlar: (kod, qisqa nom). */
    val targets: List<Pair<String, String>> = listOf("uz" to "UZ", "uzc" to "ЎЗ", APP to "↗")

    /** Saqlangan maqsad noma'lum bo'lsa — yangi alifbo. */
    fun knownTarget(code: String): String = if (targets.any { it.first == code }) code else "uz"

    fun shortName(code: String): String = targets.first { it.first == knownTarget(code) }.second

    /** Panelda ko'rinadigan nom. */
    fun displayName(code: String): String = when (knownTarget(code)) {
        "uzc" -> "Ўзбек"
        APP -> "Tarjimon ↗"
        else -> "Özbek"
    }

    /**
     * Matnni tanlangan o'zbekcha yozuvga o'tkazadi; maqsad yozuv bo'lmasa — null.
     * Lotin qismida ö ğ ş ç bo'lmasa (yoki oʻ gʻ bo'lsa) u eski imlo deb olinadi: sh -> ş, ch -> ç.
     */
    fun offline(text: String, target: String): String? {
        if (target != "uz" && target != "uzc") return null
        val old = UzScript.hasOldMarks(text) || !UzScript.looksNewUzbek(text)
        return if (target == "uz") UzScript.toNew(text, old) else UzScript.toCyrillic(text, old)
    }
}
