package uz.alifbo.klaviatura

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ComponentName
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.UserNotAuthenticatedException
import android.text.InputType
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.security.KeyStoreException
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Telefon kalitlari örnida: haqiqiy şifrlaş, lekin qulf va bekor böliş qölda boşqariladi. */
private class FakeKeys : VaultKeys {
    var secure = true
    var authed = true
    var invalid = false
    var storeFails = false
    var generated = 0
    private var key: ByteArray? = null

    override fun deviceSecure(ctx: Context) = secure
    override fun has(): Boolean {
        if (storeFails) throw KeyStoreException("vaqtinçalik")
        return key != null
    }

    override fun generate() {
        key = VaultCrypto.randomBytes(32)
        invalid = false
        generated++
    }

    override fun dead() = invalid || key == null

    // oçiq kalit bekor bölgandan keyin ham şifrlayveradi (haqiqiy telefondagi kabi)
    override fun encrypt(data: ByteArray) = VaultCrypto.aesEncrypt(key!!, data)
    override fun decrypt(data: ByteArray): ByteArray {
        if (invalid) throw KeyPermanentlyInvalidatedException()
        if (!authed) throw UserNotAuthenticatedException()
        return VaultCrypto.aesDecrypt(key!!, data)
    }

    override fun mac(text: String) = "m" + text.hashCode()
    override fun deleteMain() {
        key = null
    }

    override fun deleteAll() = deleteMain()
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VaultRecoveryTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val keys = FakeKeys()
    private var time = 1000L

    private fun cred(app: String, user: String, pass: String) = Cred(Vault.newId(), app, app, user, pass, time++)
    private fun file(n: String) = File(ctx.filesDir, n)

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

    /** Ikki parolli ombor va uning zaxirasi. */
    private fun omborVaZaxira(): ByteArray {
        assertEquals(Vault.Open.OPEN, Vault.tryOpen(ctx))
        Vault.remember(ctx, cred("uz.bir", "ali", "birinchi"))
        Vault.remember(ctx, cred("uz.ikki", "ali", "ikkinchi"))
        return Vault.exportBlob("bosh-parol".toCharArray())!!
    }

    private fun qaytaOch(): List<String> {
        Vault.lock()
        assertEquals(Vault.Open.OPEN, Vault.tryOpen(ctx))
        return Vault.all().map { it.pass }.sorted()
    }

    @Test
    fun kalitBekorBolsaZaxiradanTiklanadi() {
        val zaxira = omborVaZaxira()
        Vault.lock()
        keys.invalid = true
        assertEquals(Vault.Open.BROKEN, Vault.tryOpen(ctx))

        val items = Vault.readBackup(zaxira, "bosh-parol".toCharArray())!!
        assertEquals(2, items.size)
        Vault.startFresh(ctx)
        assertEquals(Vault.Open.OPEN, Vault.tryOpen(ctx))
        assertEquals(2, Vault.merge(ctx, items))
        assertEquals(listOf("birinchi", "ikkinchi"), qaytaOch())
        assertEquals(2, Vault.count(ctx))
        // eski ombor yöqotilmagan, «hammasini öçiriş» esa uni ham öçiradi
        assertTrue(ctx.filesDir.list()!!.any { it.startsWith("vault_eski_") })
        Vault.wipe(ctx)
        assertTrue(ctx.filesDir.list()!!.none { it.startsWith("vault") })
    }

    @Test
    fun faylBuzilsaKalitQoladi() {
        val zaxira = omborVaZaxira()
        Vault.lock()
        val old = file("vault.dat").readLines()
        file("vault.dat").writeText(old[0] + "\n")
        assertEquals(Vault.Open.BROKEN, Vault.tryOpen(ctx))
        Vault.startFresh(ctx)
        assertEquals(Vault.Open.OPEN, Vault.tryOpen(ctx))
        assertEquals(1, keys.generated)
        assertEquals(2, Vault.merge(ctx, Vault.readBackup(zaxira, "bosh-parol".toCharArray())!!))
        assertEquals(listOf("birinchi", "ikkinchi"), qaytaOch())
    }

    @Test
    fun bekorKalitBilanParolSaqlandiDeyilmaydi() {
        omborVaZaxira()
        Vault.lock()
        keys.invalid = true
        try {
            Vault.remember(ctx, cred("uz.uch", "ali", "uchinchi"))
            fail("saqlandi deb hisoblandi")
        } catch (e: VaultCrypto.KeyLost) {
            // kutilgan
        }
        assertFalse(file("vault_inbox.txt").exists())
    }

    @Test
    fun kalitlarOmboriOqilmasaYangiKalitTuzilmaydi() {
        omborVaZaxira()
        Vault.lock()
        keys.storeFails = true
        assertEquals(Vault.Open.BROKEN, Vault.tryOpen(ctx))
        assertEquals(1, keys.generated)
        keys.storeFails = false
        assertEquals(listOf("birinchi", "ikkinchi"), qaytaOch())
    }

    @Test
    fun kalitYoqolsaJimginaYangisiTuzilmaydi() {
        omborVaZaxira()
        Vault.lock()
        keys.deleteMain()
        assertEquals(Vault.Open.BROKEN, Vault.tryOpen(ctx))
        assertEquals(1, keys.generated)
    }

    @Test
    fun qulfliPaytdaSaqlanganiOchilgandaQoshiladi() {
        omborVaZaxira()
        Vault.lock()
        keys.authed = false
        Vault.remember(ctx, cred("uz.uch", "ali", "uchinchi"))
        assertTrue(Vault.hasEntriesFor(ctx, "uz.uch"))
        assertEquals(Vault.Open.NEED_AUTH, Vault.tryOpen(ctx))
        assertTrue(file("vault_inbox.txt").exists())
        keys.authed = true
        assertEquals(listOf("birinchi", "ikkinchi", "uchinchi"), qaytaOch())
        assertFalse(file("vault_inbox.txt").exists())
    }

    @Test
    fun bittaBuzuqSatrOmborniYopibQoymaydi() {
        omborVaZaxira()
        Vault.lock()
        file("vault_inbox.txt").writeText("chala-yozuv") // satr oxirisiz uzilgan
        Vault.remember(ctx, cred("uz.uch", "ali", "uchinchi"))
        assertEquals(listOf("birinchi", "ikkinchi", "uchinchi"), qaytaOch())
        assertEquals("chala-yozuv\n", file("vault_inbox_buzuq.txt").readText())
    }

    @Test
    fun qulfsizTelefondaYangiOmborBoshlanmaydi() {
        omborVaZaxira()
        Vault.lock()
        keys.invalid = true
        keys.secure = false
        try {
            Vault.startFresh(ctx)
            fail("qulfsiz boşlandi")
        } catch (e: VaultCrypto.NoScreenLock) {
            // kutilgan
        }
        assertTrue(file("vault.dat").exists())
    }

    @Test
    fun zaxiraYangiroqParolniBosibKetmaydi() {
        val zaxira = omborVaZaxira()
        Vault.remember(ctx, cred("uz.bir", "ali", "yangilangan"))
        assertEquals(0, Vault.merge(ctx, Vault.readBackup(zaxira, "bosh-parol".toCharArray())!!))
        assertEquals(listOf("ikkinchi", "yangilangan"), qaytaOch())
        assertNull(Vault.readBackup(zaxira, "boshqa-parol".toCharArray()))
    }

    // ---------------------------------------------------------------- saqlaşni söraş va brauzer

    @Test
    fun soralmasaSaqlanmaydi() {
        val r = SaveRequest()
        r.see("maxfiy1")
        assertNull(r.result())
        r.toggle()
        r.see("maxfiy12") // tugmadan keyin yozilgani ham kiradi
        assertEquals("maxfiy12", r.result())
        r.see("") // «Kiriş» bosildi, ilova maydonni tozaladi
        assertEquals("maxfiy12", r.result())
        r.toggle()
        assertNull(r.result())
        r.toggle()
        r.reset()
        assertNull(r.result())
        r.want("Tavsiya#1")
        assertEquals("Tavsiya#1", r.result())
        r.see("abc")
        assertNull(r.result())
    }

    @Test
    fun brauzerVaVebMaydonTaniladi() {
        val text = InputType.TYPE_CLASS_TEXT
        assertTrue(WebField.isWebType(text or InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD))
        assertTrue(WebField.isWebType(text or InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS))
        assertFalse(WebField.isWebType(text or InputType.TYPE_TEXT_VARIATION_PASSWORD))
        assertFalse(WebField.isWebType(InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD))

        assertTrue(WebField.isBrowser(ctx, "com.android.chrome"))
        val pm = shadowOf(ctx.packageManager)
        fun ilova(pkg: String, host: String?) {
            val c = ComponentName(pkg, "$pkg.Asosiy")
            pm.addActivityIfNotPresent(c)
            pm.addIntentFilterForActivity(
                c,
                IntentFilter(Intent.ACTION_VIEW).apply {
                    addCategory(Intent.CATEGORY_BROWSABLE)
                    addCategory(Intent.CATEGORY_DEFAULT)
                    addDataScheme("https")
                    if (host != null) addDataAuthority(host, null)
                },
            )
        }
        ilova("uz.notanish.brauzer", null)
        ilova("uz.oddiy.ilova", "oddiy.uz")
        assertTrue(WebField.isBrowser(ctx, "uz.notanish.brauzer"))
        assertFalse(WebField.isBrowser(ctx, "uz.oddiy.ilova"))
        assertFalse(WebField.isBrowser(ctx, "uz.yoq"))
    }
}
