package uz.alifbo.klaviatura

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.text.InputType

/**
 * Maydon noma'lum saytnikimi. Klaviatura sayt manzilini bilmaydi: brauzerdagi hamma sayt unga bitta
 * ilova bölib körinadi. Şuning uçun bunday maydonda parol saqlanmaydi va özi töldirilmaydi,
 * aks holda bir saytning paroli boşqasinikini almaştirib yuboradi yoki soxta saytga yoziladi.
 * Moodle kabi veb asosli ilova esa bitta xizmatniki: unda parol oddiy ilovadagidek saqlanadi.
 */
object WebField {
    /** Tizim brauzerligini aytmay qolsa ham taniladiganlar. */
    private val KNOWN = setOf(
        "com.android.chrome", "com.chrome.beta", "org.mozilla.firefox", "org.mozilla.focus",
        "com.opera.browser", "com.opera.mini.native", "com.opera.gx", "com.sec.android.app.sbrowser",
        "com.microsoft.emmx", "com.brave.browser", "com.yandex.browser", "com.yandex.browser.lite",
        "ru.yandex.searchplugin", "com.duckduckgo.mobile.android", "com.vivaldi.browser",
        "com.mi.globalbrowser", "com.android.browser", "com.UCMobile.intl", "com.kiwibrowser.browser",
        "com.google.android.googlequicksearchbox",
    )

    /** Brauzer emas, lekin havoladagi istalgan saytni öz içida oçadiganlar. */
    private val IN_APP_BROWSERS = listOf(
        "org.telegram.", "org.thunderdog.challegram", "com.instagram.", "com.facebook.", "com.twitter.android",
        "com.zhiliaoapp.musically", "com.ss.android.ugc.", "com.vkontakte.android", "com.linkedin.android",
        "com.reddit.frontpage", "com.snapchat.android", "com.pinterest", "com.tencent.mm", "ru.ok.android",
    )

    private val STORES = setOf(
        "com.android.vending", "com.sec.android.app.samsungapps", "com.xiaomi.mipicks",
        "com.huawei.appmarket", "ru.vk.store",
    )

    private val cache = HashMap<String, Boolean>()

    /**
     * Sayt manzilini aytganda işonsa böladigan brauzer: taniş va telefon bilan kelgan yoki dökondan örnatilgan.
     * Fayldan örnatilgan soxta «brauzer» istalgan sayt nomini aytib, uning parolini olib qöyişi mumkin.
     */
    fun isTrustedBrowser(ctx: Context, pkg: String): Boolean = pkg in KNOWN && try {
        val pm = ctx.packageManager
        val system = pm.getApplicationInfo(pkg, 0).flags and ApplicationInfo.FLAG_SYSTEM != 0
        system || pm.getInstallerPackageName(pkg) in STORES
    } catch (t: Throwable) {
        false
    }

    /** [wasUnknown] — şu ilovadagi oldingi holat: parol körsatilganda maydon turi vebligini aytmay qoladi. */
    fun isUnknownSite(ctx: Context, pkg: String, inputType: Int, wasUnknown: Boolean): Boolean =
        isBrowser(ctx, pkg) ||
            (IN_APP_BROWSERS.any { pkg.startsWith(it) } && (wasUnknown || isWebType(inputType)))

    /** Sahifa içidagi maydonlar özini alohida tur bilan bildiradi. */
    fun isWebType(inputType: Int): Boolean {
        if (inputType and InputType.TYPE_MASK_CLASS != InputType.TYPE_CLASS_TEXT) return false
        val v = inputType and InputType.TYPE_MASK_VARIATION
        return v == InputType.TYPE_TEXT_VARIATION_WEB_EDIT_TEXT ||
            v == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS ||
            v == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
    }

    /** Istalgan sayt havolasini oça oladigan ilova: brauzer. */
    fun isBrowser(ctx: Context, pkg: String): Boolean {
        if (pkg.isEmpty()) return false
        if (pkg in KNOWN) return true
        return cache.getOrPut(pkg) {
            try {
                val i = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com/"))
                    .addCategory(Intent.CATEGORY_BROWSABLE)
                    .setPackage(pkg)
                ctx.packageManager.queryIntentActivities(i, PackageManager.MATCH_ALL).isNotEmpty()
            } catch (t: Throwable) {
                false
            }
        }
    }
}

/**
 * Parolni saqlaş faqat foydalanuvçi qatordagi «Eslab qoliş» ni bosganda böladi.
 * Matn maydondan çiqqunça kuzatiladi: tugma bosilgandan keyin yozilgan harflar ham saqlanadi.
 */
class SaveRequest {
    var wanted = false
        private set
    private var text = ""

    fun reset() {
        wanted = false
        text = ""
    }

    fun toggle() {
        wanted = !wanted
    }

    /** Söz taklif qilgan parol yozildi: u yöqolmasligi uçun albatta saqlanadi. */
    fun want(password: String) {
        wanted = true
        text = password
    }

    /** Maydondagi yangi holat. «Kiriş» bosilganda ilova maydonni birdan tozalasa, yozilgani esda qoladi. */
    fun see(now: String) {
        if (now.isEmpty() && text.length > 1) return
        text = now
    }

    /** Saqlanadigan parol yoki null. */
    fun result(): String? = text.takeIf { wanted && it.length in MIN..MAX }

    companion object {
        const val MIN = 4
        const val MAX = 200
    }
}

/** Kiriş şakli holati: yaqinda yozilgan login va joriy maydondagi matn. Faqat xotirada turadi. */
class LoginSession {
    val save = SaveRequest()

    /** Joriy maydonda oxirgi körilgan matn. */
    var live: String? = null
        private set
    private var user: Triple<String, String, Long>? = null

    fun see(text: String) {
        live = text
        save.see(text)
    }

    fun reset() {
        live = null
        save.reset()
    }

    /** Şu ilovada oxirgi 10 daqiqada yozilgan login (bölmasa boş). */
    fun user(pkg: String, now: Long): String =
        user?.takeIf { it.first == pkg && now - it.third < 10 * 60_000L }?.second ?: ""

    /**
     * Maydondan çiqildi: login eslab qolinadi, parol esa saqlaş söralgan bölsa qaytariladi.
     * [fresh] — maydondan hozir öqilgan matn; ulaniş allaqaçon yangi maydonniki bölsa null.
     */
    fun leave(pkg: String, kind: FieldKind, fresh: String?, now: Long): String? {
        if (kind.isPassword) {
            if (fresh != null) save.see(fresh)
            return save.result()
        }
        if (kind == FieldKind.OTHER) return null
        val t = (fresh?.takeIf { it.isNotEmpty() } ?: live ?: return null).trim()
        if (t.isNotEmpty() && t.length <= 100 && '\n' !in t) user = Triple(pkg, t, now)
        return null
    }

    companion object {
        /**
         * Boşqa maydonga ötildimi. Veb-sahifada login va parol bitta oynada turadi: Android ular orasida
         * «maydon tugadi» demaydi, faqat [restarting] bilan yangi turni aytadi.
         */
        fun moved(restarting: Boolean, oldPkg: String, newPkg: String, old: FieldKind, new: FieldKind): Boolean =
            !restarting || oldPkg != newPkg || old != new
    }
}
