package uz.alifbo.klaviatura

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.view.View
import android.view.autofill.AutofillId
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AutofillTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val keys = FakeKeys()

    @Before
    fun boshi() {
        VaultCrypto.keys = keys
        Vault.wipe(ctx)
    }

    @After
    fun oxiri() {
        Vault.wipe(ctx)
        VaultCrypto.keys = AndroidVaultKeys
    }

    private fun n(id: Int, type: String, auto: String = "", name: String = "", text: String = "", host: String = "moodle.uz", scheme: String = "https") =
        FormNode(id, host, scheme, type, auto, name, 0, text)

    @Test
    fun saytManziliToliqMosKelishiShart() {
        val k = LoginForm.siteKey("bank.uz", "https")
        assertEquals(k, LoginForm.siteKey("www.Bank.uz", "HTTPS"))
        assertNotEquals(k, LoginForm.siteKey("bank.uz.soxta.com", "https"))
        assertNotEquals(k, LoginForm.siteKey("soxta-bank.uz", "https"))
        assertNotEquals(k, LoginForm.siteKey("kabinet.bank.uz", "https"))
        assertNotEquals(k, LoginForm.siteKey("bank.uz", "http"))
        assertNull(LoginForm.siteKey("bank.uz", ""))
        assertNull(LoginForm.siteKey("", "https"))
        assertNull(LoginForm.siteKey("bank.uz@soxta.com", "https"))
    }

    @Test
    fun kirishShakliTopiladi() {
        val f = LoginForm.find(
            listOf(n(1, "search", name = "q"), n(2, "text", name = "username", text = "ali"), n(3, "password", text = "sir12345"), n(4, "text", name = "kod")),
        )!!
        assertEquals("web:moodle.uz", f.key)
        assertEquals(listOf(2, 3), f.fillIds)
        assertEquals("sir12345", f.typedPassword())
        // nomi noma'lum bölsa, paroldan oldingi eng yaqin matn maydoni login sanaladi
        assertEquals(2, LoginForm.find(listOf(n(1, "text"), n(2, "text"), n(3, "password")))!!.user!!.id)
        assertNull(LoginForm.find(listOf(n(1, "text", name = "username"))))
        assertNull(LoginForm.find(listOf(n(1, "password", auto = "one-time-code"))))
    }

    @Test
    fun parolAlmashtirishdaYangisiSaqlanadi() {
        val f = LoginForm.find(listOf(n(1, "password", text = "eski1"), n(2, "password", text = "yangi22"), n(3, "password", text = "yangi22")))!!
        assertNull(f.fill)
        assertEquals("yangi22", f.typedPassword())
        val g = LoginForm.find(listOf(n(1, "password", "current-password", text = "eski1"), n(2, "password", "new-password", text = "yangi22")))!!
        assertEquals(1, g.fill!!.id)
        assertEquals("yangi22", g.typedPassword())
        assertNull(LoginForm.find(listOf(n(1, "email"), n(2, "password", "new-password")))!!.fill)
    }

    @Test
    fun boshqaSaytningIchkiOynasiAralashmaydi() {
        val f = LoginForm.find(listOf(n(1, "text", name = "login", host = "reklama.com"), n(2, "password"), n(3, "password", host = "reklama.com")))!!
        assertNull(f.user)
        assertEquals(listOf(2), f.passwords.map { it.id })
    }

    @Test
    fun soxtaBrauzergaIshonilmaydi() {
        fun ornat(pkg: String, installer: String?, system: Boolean = false) {
            shadowOf(ctx.packageManager).installPackage(
                PackageInfo().apply {
                    packageName = pkg
                    applicationInfo = ApplicationInfo().apply {
                        packageName = pkg
                        flags = if (system) ApplicationInfo.FLAG_SYSTEM else 0
                    }
                },
            )
            if (installer != null) ctx.packageManager.setInstallerPackageName(pkg, installer)
        }
        ornat("com.android.chrome", null, system = true)
        ornat("org.mozilla.firefox", "com.android.vending")
        ornat("com.brave.browser", null)
        ornat("uz.notanish", "com.android.vending")
        assertTrue(WebField.isTrustedBrowser(ctx, "com.android.chrome"))
        assertTrue(WebField.isTrustedBrowser(ctx, "org.mozilla.firefox"))
        assertFalse(WebField.isTrustedBrowser(ctx, "com.brave.browser"))
        assertFalse(WebField.isTrustedBrowser(ctx, "uz.notanish"))
        assertFalse(WebField.isTrustedBrowser(ctx, "com.opera.browser"))
    }

    /** Tizimga beriladigan javob haqiqatan tuziladi: oçiq, qulfli va boş omborda. */
    @Test
    fun tizimJavobiTuziladi() {
        fun id(): AutofillId = View(ctx).autofillId
        val form = LoginForm.find(
            listOf(FormNode(id(), "moodle.uz", "https", "text"), FormNode(id(), "moodle.uz", "https", "password")),
        )!!
        assertNull(SozAutofill.response(ctx, form, offerSave = false, unlocked = false))
        assertNotNull(SozAutofill.response(ctx, form, offerSave = true, unlocked = false))

        assertEquals(Vault.Open.OPEN, Vault.tryOpen(ctx))
        Vault.remember(ctx, Cred(Vault.newId(), form.key, form.host, "ali", "sir12345", 1000))
        assertNotNull(SozAutofill.response(ctx, form, offerSave = false, unlocked = false))
        assertNull(SozAutofill.response(ctx, form.copy(key = "web:boshqa.uz"), offerSave = false, unlocked = false))
        Vault.lock()
        assertNotNull(SozAutofill.response(ctx, form, offerSave = false, unlocked = false))
        assertNull(SozAutofill.response(ctx, form.copy(key = "http:moodle.uz"), offerSave = false, unlocked = false))

        val v = android.view.LayoutInflater.from(ctx).inflate(R.layout.autofill_item, FrameLayout(ctx), false)
        assertNotNull(v.findViewById<TextView>(R.id.autofill_title))
    }
}
