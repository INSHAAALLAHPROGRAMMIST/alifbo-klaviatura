package uz.alifbo.klaviatura

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset

/**
 * Boşqa parol menejeridan (Yandex Brauzer, Chrome va h.k.) çiqarilgan jadvalni öqiş.
 * Ustunlar tartibiga emas, nomiga qaraladi. Hammasi xotirada, diskka oçiq holda heç narsa yozilmaydi.
 */
object PasswordImport {
    /** Fayl parollar jadvali emas. */
    class NotPasswords : Exception("Faylda parollar jadvali topilmadi")

    /**
     * [skipped] — sayt manzili yoki paroli yöq satrlar;
     * [clashes] — bitta saytda bitta login uçun ikki xil parol: ombor bittasini saqlaydi, oxirgisi olinadi.
     */
    data class Table(val items: List<Cred>, val skipped: Int, val clashes: Int)

    /** Omborga qöşişdan oldingi hisob. [kept] — Söz'da boşqa parol bor, u almaştirilmaydi. */
    data class Plan(val fresh: List<Cred>, val same: Int, val kept: Int)

    private val URL = listOf("url", "web_url", "login_uri", "website", "web site", "site", "hostname", "origin", "address")
    private val USER = listOf("username", "login", "login_username", "user name", "user", "email")
    private val PASS = listOf("password", "login_password", "pass")
    private val NAME = listOf("name", "title")

    private const val MAX_FIELD = 1000

    /** Arxiv içidagi jadval fayli; bitta fayl bölsa kengaytmasidan qat'i nazar öşa. */
    fun pick(zip: LockedZip): LockedZip.Entry {
        val files = zip.entries.filter { !it.folder }
        return files.firstOrNull { it.name.endsWith(".csv", ignoreCase = true) } ?: files.singleOrNull() ?: throw NotPasswords()
    }

    fun decode(b: ByteArray): String {
        fun strict(cs: Charset) = cs.newDecoder().decode(ByteBuffer.wrap(b)).toString()
        val s = try {
            strict(Charsets.UTF_8)
        } catch (e: CharacterCodingException) {
            String(b, Charset.forName("windows-1251"))
        }
        return s.removePrefix("\uFEFF")
    }

    /** Qöştirnoqli jadval: maydon içida ajratgiç, yangi satr va ikkilangan qöştirnoq böla oladi. */
    fun rows(text: String, sep: Char): List<List<String>> {
        val out = ArrayList<List<String>>()
        var row = ArrayList<String>()
        val f = StringBuilder()
        var quoted = false
        var i = 0
        fun endRow() {
            row.add(f.toString())
            f.setLength(0)
            if (row.size > 1 || row[0].isNotEmpty()) out.add(row)
            row = ArrayList()
        }
        while (i < text.length) {
            val c = text[i]
            when {
                quoted -> if (c != '"') {
                    f.append(c)
                } else if (i + 1 < text.length && text[i + 1] == '"') {
                    f.append('"')
                    i++
                } else {
                    quoted = false
                }
                c == '"' && f.length == 0 -> quoted = true
                c == sep -> {
                    row.add(f.toString())
                    f.setLength(0)
                }
                c == '\n' || c == '\r' -> {
                    if (c == '\r' && i + 1 < text.length && text[i + 1] == '\n') i++
                    endRow()
                }
                else -> f.append(c)
            }
            i++
        }
        if (f.isNotEmpty() || row.isNotEmpty()) endRow()
        return out
    }

    /**
     * Manzilning ombordagi kaliti: sayt uçun `web:…`, Android ilovasi uçun paket nomi.
     * Sxemasiz yozilgan manzil https deb olinadi.
     */
    fun key(url: String): String? {
        val u = url.trim()
        val at = u.indexOf("://")
        val scheme = if (at < 0) "https" else u.substring(0, at).lowercase()
        val rest = if (at < 0) u else u.substring(at + 3)
        if (scheme == "android") {
            return rest.substringAfterLast('@').trim('/').takeIf { p -> '.' in p && p.all { it.isLetterOrDigit() || it == '.' || it == '_' } }
        }
        val host = rest.takeWhile { it != '/' && it != '?' && it != '#' }.substringAfterLast('@')
        val bare = if (host.startsWith("[")) host.substringBefore(']') + "]" else host.substringBefore(':')
        if (at < 0 && '.' !in bare) return null
        return LoginForm.siteKey(bare, scheme)
    }

    /**
     * [appLabel] — telefondagi ilova nomi (örnatilmagan bölsa null).
     * Yozuv vaqti nol qilib qöyiladi: faylda sana yöq, şuning uçun u Söz'da saqlangan parolni bosib ketmaydi.
     */
    fun parse(text: String, newId: () -> String, appLabel: (String) -> String?): Table {
        val head = text.lineSequence().firstOrNull { it.isNotBlank() } ?: throw NotPasswords()
        val sep = listOf(',', ';', '\t').maxByOrNull { s -> head.count { it == s } }!!
        val rows = rows(text, sep)
        val names = rows.firstOrNull()?.map { it.trim().lowercase() } ?: throw NotPasswords()
        fun col(known: List<String>) = known.firstNotNullOfOrNull { k -> names.indexOf(k).takeIf { it >= 0 } } ?: -1
        val url = col(URL)
        val user = col(USER)
        val pass = col(PASS)
        val name = col(NAME)
        if (url < 0 || pass < 0) throw NotPasswords()

        val found = LinkedHashMap<Pair<String, String>, Cred>()
        var skipped = 0
        var clashes = 0
        for (r in rows.drop(1)) {
            val p = r.getOrElse(pass) { "" }
            val login = r.getOrElse(user) { "" }.trim()
            val app = key(r.getOrElse(url) { "" })
            if (app == null || p.isEmpty() || p.length > MAX_FIELD || login.length > MAX_FIELD) {
                skipped++
                continue
            }
            val label = if (':' in app) app.substringAfter(':') else appLabel(app) ?: r.getOrElse(name) { "" }.trim().ifEmpty { app }
            val id = app to login.lowercase()
            val old = found[id]
            if (old != null && old.pass != p) clashes++
            found[id] = Cred(old?.id ?: newId(), app, label, login, p, 0)
        }
        return Table(found.values.sortedBy { it.label.lowercase() }, skipped, clashes)
    }

    fun plan(items: List<Cred>, saved: List<Cred>): Plan {
        val have = saved.associateBy { it.app to it.user.lowercase() }
        val fresh = ArrayList<Cred>()
        var same = 0
        var kept = 0
        for (c in items) {
            val old = have[c.app to c.user.lowercase()]
            when {
                old == null -> fresh.add(c)
                old.pass == c.pass -> same++
                // avval ham fayldan kelgan: yangi fayldagisi olinadi
                old.updated == 0L -> fresh.add(c)
                else -> kept++
            }
        }
        return Plan(fresh, same, kept)
    }
}
