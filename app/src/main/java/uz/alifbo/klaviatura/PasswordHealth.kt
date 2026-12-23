package uz.alifbo.klaviatura

/** Saqlangan parollar ahvoli: zaif va bir neça joyda takrorlanganlar. Hammasi telefonda hisoblanadi. */
object PasswordHealth {
    /** [weak] — oson topiladi; [shared] — aynan şu parol neçta joyda (özi bilan) işlatilgan. */
    data class Item(val cred: Cred, val weak: Boolean, val shared: Int) {
        val flagged: Boolean get() = weak || shared > 1
    }

    /** E'tibor talab qiladiganlar tepada, qolgani nom tartibida. */
    fun check(all: List<Cred>): List<Item> {
        // bitta joydagi ikki login emas, turli joylar sanaladi
        val places = all.filter { it.pass.isNotEmpty() }.groupBy { it.pass }.mapValues { e -> e.value.distinctBy { it.app }.size }
        return all.map { Item(it, PasswordGen.isWeak(it.pass), places[it.pass] ?: 0) }
            .sortedWith(compareBy({ !it.flagged }, { name(it.cred).lowercase() }, { it.cred.user.lowercase() }))
    }

    fun name(c: Cred): String = c.label.ifEmpty { c.app.removePrefix("web:").removePrefix("http:") }

    /** Kiriş qayerniki: sayt (şifrlanmagani alohida aytiladi) yoki ilova. */
    fun kind(c: Cred): String = when {
        c.app.startsWith("web:") -> "sayt"
        c.app.startsWith("http:") -> "sayt, şifrlanmagan (http)"
        else -> "ilova"
    }

    fun summary(items: List<Item>): String {
        val weak = items.count { it.weak }
        val shared = items.count { it.shared > 1 }
        return "${items.size} ta parol" + when {
            weak == 0 && shared == 0 -> ". Zaif yoki takrorlangani yöq"
            else -> listOfNotNull(
                "$weak tasi zaif".takeIf { weak > 0 },
                "$shared tasi takrorlangan".takeIf { shared > 0 },
            ).joinToString(", ", prefix = ": ")
        }
    }
}
