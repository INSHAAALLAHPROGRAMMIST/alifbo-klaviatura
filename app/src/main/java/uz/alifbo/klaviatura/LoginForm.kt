package uz.alifbo.klaviatura

import android.text.InputType

/** Sahifadagi bitta maydon. [T] — uning belgisi (telefonda AutofillId, testda oddiy raqam). */
data class FormNode<T>(
    val id: T,
    val host: String,
    val scheme: String,
    val htmlType: String = "",
    val autocomplete: String = "",
    val name: String = "",
    val inputType: Int = 0,
    val text: String = "",
) {
    private val auto = autocomplete.lowercase().split(' ')

    val isPassword: Boolean
        get() = "one-time-code" !in auto &&
            (htmlType == "password" || (htmlType.isEmpty() && FieldKind.isPasswordType(inputType)) ||
                "current-password" in auto || "new-password" in auto)
    val isNewPassword: Boolean get() = isPassword && "new-password" in auto
    val isCurrentPassword: Boolean get() = isPassword && "current-password" in auto

    /** Aniq login maydoni. */
    val isUserHint: Boolean
        get() = !isPassword && (
            "username" in auto || "email" in auto || htmlType == "email" ||
                HINTS.any { it in name.lowercase() }
            )

    /** Login böla oladigan maydon (parol oldida tursa). */
    val isTextual: Boolean
        get() = !isPassword && "one-time-code" !in auto && when (htmlType) {
            "text", "email", "tel" -> true
            "" -> inputType and InputType.TYPE_MASK_CLASS == InputType.TYPE_CLASS_TEXT
            else -> false
        }

    private companion object {
        val HINTS = listOf("user", "login", "email")
    }
}

/** Kiriş şakli: qaysi sayt, login va parol maydonlari. */
data class LoginForm<T>(
    /** Ombordagi kalit: sayt nomi bilan. */
    val key: String,
    val host: String,
    val user: FormNode<T>?,
    /** Töldiriladigan parol maydoni; röyxatdan ötiş va parol almaştirişda null. */
    val fill: FormNode<T>?,
    val passwords: List<FormNode<T>>,
) {
    val fillIds: List<T> get() = listOfNotNull(user?.id, fill?.id)

    /** Yuborilgan şakldan saqlanadigan parol: yangi parol bölsa, eskisi emas, öşa. */
    fun typedPassword(): String {
        val filled = passwords.filter { it.text.isNotEmpty() }
        filled.lastOrNull { it.isNewPassword }?.let { return it.text }
        // «yangi» va «takrorlang» maydonlari bir xil böladi
        filled.groupBy { it.text }.entries.firstOrNull { it.value.size > 1 }?.let { return it.key }
        return filled.lastOrNull()?.text ?: ""
    }

    companion object {
        private const val WEB = "web:"
        private const val PLAIN = "http:"

        /**
         * Saytning ombordagi kaliti yoki null. Manzil töliq mos kelişi kerak: `bank.uz` paroli
         * `bank.uz.soxta.com` da ham, şifrlanmagan (http) nusxasida ham taklif qilinmaydi.
         */
        fun siteKey(host: String, scheme: String): String? {
            val h = host.trim().trimEnd('.').lowercase().removePrefix("www.")
            if (h.isEmpty() || h.any { it.isWhitespace() || it == '/' || it == '@' }) return null
            return when (scheme.lowercase()) {
                "https" -> WEB + h
                "http" -> PLAIN + h
                else -> null
            }
        }

        fun <T> find(nodes: List<FormNode<T>>): LoginForm<T>? {
            val first = nodes.indexOfFirst { it.isPassword }
            if (first < 0) return null
            val p = nodes[first]
            val key = siteKey(p.host, p.scheme) ?: return null
            // boşqa saytdan qöyilgan içki oyna (reklama, soxta şakl) aralaşmasin
            fun same(n: FormNode<T>) = siteKey(n.host, n.scheme) == key
            val passwords = nodes.filter { it.isPassword && same(it) }
            val before = nodes.subList(0, first).filter { it.isTextual && same(it) }
            val user = before.lastOrNull { it.isUserHint } ?: before.lastOrNull()
            val fill = passwords.singleOrNull { it.isCurrentPassword }
                ?: passwords.singleOrNull()?.takeIf { !it.isNewPassword }
            return LoginForm(key, key.substringAfter(':'), user, fill, passwords)
        }
    }
}
