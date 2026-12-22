package uz.alifbo.klaviatura

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.text.InputType

/**
 * Maydon veb-sahifa içidami. Klaviatura sayt manzilini bilmaydi: brauzerdagi hamma sayt unga bitta
 * ilova bölib körinadi. Şuning uçun bunday maydonda parol saqlanmaydi va özi töldirilmaydi,
 * aks holda bir saytning paroli boşqasinikini almaştirib yuboradi yoki soxta saytga yoziladi.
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

    private val cache = HashMap<String, Boolean>()

    /** Sahifa içidagi maydonlar özini alohida tur bilan bildiradi (ilova içida oçilgan sahifada ham). */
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
