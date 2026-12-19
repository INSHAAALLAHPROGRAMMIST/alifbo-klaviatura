package uz.alifbo.klaviatura

/**
 * Buferda saqlanmasligi kerak matnlar: bank SMS kodlari va karta raqamlari odatda "maxfiy" (IS_SENSITIVE)
 * belgisisiz nusxalanadi, shuning uçun matnning özidan taniladi. Sof funksiyalar: Android kerak emas.
 */
object ClipGuard {
    // faqat ASCII raqamlar: "482913", "482 913", "482-913", "4829 1357"
    private val shortCode = Regex("^(?:[0-9]{4,8}|[0-9]{3}[ -][0-9]{3}|[0-9]{4}[ -][0-9]{4})$")

    // 13–19 raqam, orada bo'şliq yoki defis bölişi mümkin (karta raqami yozilişi)
    private val cardLike = Regex("^[0-9](?:[0-9 -]{11,22})[0-9]$")

    /** Matn bitta tasdiq kodi (4–8 raqam) yoki Luhn tekşiruvidan ötgan karta raqamiga o'xşaydimi. */
    fun looksSecret(text: String): Boolean = isShortCode(text) || isCardNumber(text)

    /** Faqat 4–8 xonali kod (ichida bitta bo'şliq/defis bölişi mümkin). */
    fun isShortCode(text: String): Boolean = shortCode.matches(text.trim())

    /** 13–19 xonali raqam (bo'şliq/defis bilan ham) va Luhn tekşiruvidan ötadi. */
    fun isCardNumber(text: String): Boolean {
        val t = text.trim()
        if (!cardLike.matches(t)) return false
        val digits = t.filter { it in '0'..'9' }
        return digits.length in 13..19 && luhn(digits)
    }

    internal fun luhn(digits: String): Boolean {
        var sum = 0
        var second = false
        for (i in digits.length - 1 downTo 0) {
            var n = digits[i] - '0'
            if (second) {
                n *= 2
                if (n > 9) n -= 9
            }
            sum += n
            second = !second
        }
        return sum % 10 == 0
    }
}
