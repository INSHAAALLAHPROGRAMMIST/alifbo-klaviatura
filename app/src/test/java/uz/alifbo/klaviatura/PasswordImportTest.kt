package uz.alifbo.klaviatura

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import java.io.ByteArrayInputStream
import java.io.File
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlertDialog

/** Arxivlar 7-Zip bilan tuzilgan (töqima parollar): öqigiç özi yozgan narsani emas, begona dastur faylini oçadi. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PasswordImportTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val pass = "Maxfiy-123"

    @Before
    fun boshi() {
        VaultCrypto.keys = FakeKeys()
        Vault.wipe(ctx)
        assertEquals(Vault.Open.OPEN, Vault.tryOpen(ctx))
    }

    @After
    fun oxiri() {
        Vault.wipe(ctx)
        VaultCrypto.keys = AndroidVaultKeys
    }

    private fun res(n: String) = javaClass.getResourceAsStream("/import/$n")!!.use { it.readBytes() }
    private fun table(text: String = PasswordImport.decode(res("parollar.csv"))): PasswordImport.Table {
        var i = 0
        return PasswordImport.parse(text, { "id${i++}" }, { if (it == "uz.click.app") "Click" else null })
    }

    @Test
    fun qulflanganArxivOchiladi() {
        for (n in listOf("aes256.zip", "aes128.zip", "eski.zip", "siqilmagan.zip", "oddiy.zip")) {
            val zip = LockedZip(res(n))
            val e = PasswordImport.pick(zip)
            assertEquals(n, n != "oddiy.zip", e.locked)
            assertArrayEquals(n, res("parollar.csv"), zip.read(e, pass.toCharArray()))
        }
    }

    @Test
    fun notogriParolAytiladi() {
        for (n in listOf("aes256.zip", "aes128.zip", "eski.zip", "siqilmagan.zip")) {
            val zip = LockedZip(res(n))
            val e = PasswordImport.pick(zip)
            // eski usulda 256 tadan bir parol birinçi tekşiruvdan ötadi: uni CRC uşlaşi kerak
            for (i in 0 until 600) {
                assertThrows(n, LockedZip.WrongPassword::class.java) { zip.read(e, "xato$i".toCharArray()) }
                if (n != "eski.zip" && i > 5) break
            }
            assertThrows(n, LockedZip.WrongPassword::class.java) { zip.read(e, CharArray(0)) }
        }
    }

    @Test
    fun buzuqArxivQulatmaydi() {
        val whole = res("aes256.zip")
        for (n in listOf(4, 30, 100, whole.size - 30, whole.size - 1)) {
            assertThrows(LockedZip.Broken::class.java) { LockedZip(whole.copyOf(n)).let { it.read(it.entries[0], pass.toCharArray()) } }
        }
        // şifrlangan qismidagi bitta bayt özgarsa ham matn qaytarilmaydi
        val bad = whole.copyOf().also { it[100] = (it[100] + 1).toByte() }
        assertThrows(Exception::class.java) { LockedZip(bad).let { it.read(it.entries[0], pass.toCharArray()) } }
        assertFalse(LockedZip.looksLikeZip("url,username,password".toByteArray()))
    }

    @Test
    fun jadvalOqiladi() {
        val t = table()
        val by = t.items.associateBy { it.app }
        assertEquals(setOf("web:moodle.uz", "web:my.gov.uz", "http:eski.uz", "uz.click.app", "web:ikki.uz"), by.keys)
        assertEquals("to,sh\"k 1", by["web:moodle.uz"]!!.pass)
        assertEquals("alisher", by["web:moodle.uz"]!!.user)
        assertEquals("Parol-Şğ7", by["web:my.gov.uz"]!!.pass)
        assertEquals("Click", by["uz.click.app"]!!.label)
        assertEquals("+998901234567", by["uz.click.app"]!!.user)
        assertEquals("ikkinchi", by["web:ikki.uz"]!!.pass)
        assertEquals(2, t.skipped)
        assertEquals(1, t.clashes)
    }

    @Test
    fun ustunlarTartibiMuhimEmas() {
        val chrome = table("\uFEFFname,url,username,password,note\r\nMoodle,https://moodle.uz/,ali,p1,\r\n").items.single()
        assertEquals(listOf("web:moodle.uz", "ali", "p1"), listOf(chrome.app, chrome.user, chrome.pass))
        assertEquals("p;2", table("password;login;url\n\"p;2\";ali;moodle.uz").items.single().pass)
        assertThrows(PasswordImport.NotPasswords::class.java) { table("ism,familiya\nAli,Valiyev") }
        assertThrows(PasswordImport.NotPasswords::class.java) { table("") }
    }

    @Test
    fun manzilKaliti() {
        assertEquals("web:bank.uz", PasswordImport.key("https://ali:x@www.Bank.uz:8443/a@b?c"))
        assertEquals("web:bank.uz", PasswordImport.key("bank.uz/kirish"))
        assertEquals("org.telegram.messenger", PasswordImport.key("android://a-_==@org.telegram.messenger/"))
        for (bad in listOf("", "chrome://settings", "ftp://bank.uz", "eslatma", "android://x")) assertNull(bad, PasswordImport.key(bad))
    }

    @Test
    fun sozdagiParolAlmashtirilmaydi() {
        Vault.remember(ctx, Cred("1", "web:moodle.uz", "moodle.uz", "Alisher", "yangiroq", 500))
        Vault.remember(ctx, Cred("2", "http:eski.uz", "eski.uz", "eski", "past1", 500))
        val t = table()
        val plan = PasswordImport.plan(t.items, Vault.all())
        assertEquals(listOf(3, 1, 1), listOf(plan.fresh.size, plan.same, plan.kept))
        assertEquals(3, Vault.merge(ctx, plan.fresh))
        // hisobni çetlab ötsa ham ombor özi himoya qiladi
        assertEquals(0, Vault.merge(ctx, t.items))
        assertEquals("yangiroq", Vault.forApp("web:moodle.uz").single().pass)

        Vault.lock()
        assertTrue(Vault.hasEntriesFor(ctx, "web:my.gov.uz"))
        assertFalse(Vault.hasEntriesFor(ctx, "web:yoq.uz"))
        assertEquals(5, Vault.count(ctx))
        assertEquals(Vault.Open.OPEN, Vault.tryOpen(ctx))
        assertEquals("Parol-Şğ7", Vault.forApp("web:my.gov.uz").single().pass)
        // keyin saytda özgartirilgan parol köçirilganini almaştiradi
        Vault.remember(ctx, Cred("9", "web:my.gov.uz", "my.gov.uz", "ali@mail.uz", "eng yangi", 900))
        assertEquals("eng yangi", Vault.forApp("web:my.gov.uz").single().pass)
    }

    @Test
    fun korsatkichKeshiVaEskiFayl() {
        val keys = object : VaultKeys by FakeKeys() {
            var macs = 0
            private val base = VaultCrypto.keys
            override fun has() = base.has()
            override fun generate() = base.generate()
            override fun dead() = base.dead()
            override fun encrypt(data: ByteArray) = base.encrypt(data)
            override fun decrypt(data: ByteArray) = base.decrypt(data)
            override fun mac(text: String): String {
                macs++
                return base.mac(text)
            }
        }
        VaultCrypto.keys = keys
        val many = (1..300).map { Cred("i$it", "web:s$it.uz", "s$it.uz", "u", "parol$it", 0) }
        assertEquals(300, Vault.merge(ctx, many))
        assertEquals(300, keys.macs)
        Vault.lock()
        assertEquals(Vault.Open.OPEN, Vault.tryOpen(ctx))
        Vault.remember(ctx, Cred("y", "web:yangi.uz", "yangi.uz", "u", "p123", 5))
        assertEquals(301, keys.macs)
        assertEquals(301, Vault.count(ctx))

        // uçinçi satrsiz eski ombor ham oçiladi
        Vault.lock()
        val f = File(ctx.filesDir, "vault.dat")
        assertFalse("uz" in f.readText().substringAfterLast('\n'))
        f.writeText(f.readLines().take(2).joinToString("\n", postfix = "\n"))
        assertEquals(Vault.Open.OPEN, Vault.tryOpen(ctx))
        assertEquals(301, Vault.all().size)
    }

    // ---------------------------------------------------------------- sozlamalar oynasi

    private fun wait(what: String, ok: () -> Boolean) {
        val end = System.currentTimeMillis() + 10_000
        while (!ok()) {
            assertTrue("kutildi: $what", System.currentTimeMillis() < end)
            Thread.sleep(20)
            shadowOf(Looper.getMainLooper()).idle()
        }
    }

    private fun dialog(): AlertDialog? = ShadowAlertDialog.getLatestAlertDialog()
    private fun title() = dialog()?.let { shadowOf(it).title?.toString() }.orEmpty()
    private fun message() = shadowOf(dialog()).message?.toString().orEmpty()
    private fun yes() {
        dialog()!!.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        shadowOf(Looper.getMainLooper()).idle()
    }
    private fun all(v: View): List<View> = listOf(v) + if (v is ViewGroup) (0 until v.childCount).flatMap { all(v.getChildAt(it)) } else emptyList()

    @Test
    fun sozlamalardanKochirish() {
        val c = Robolectric.buildActivity(SettingsActivity::class.java).setup()
        val a = c.get()
        all(a.window.decorView).filterIsInstance<TextView>().first { it.text.startsWith("Boşqa menejerdan") }.performClick()
        yes()
        val asked = shadowOf(a).nextStartedActivityForResult
        assertEquals(Intent.ACTION_OPEN_DOCUMENT, asked.intent.action)
        val uri = Uri.parse("content://sinov/parollar.zip")
        shadowOf(ctx.contentResolver).registerInputStream(uri, ByteArrayInputStream(res("aes256.zip")))
        shadowOf(a).receiveResult(asked.intent, Activity.RESULT_OK, Intent().setData(uri))

        assertEquals("Arxiv qulflangan", title())
        all(dialog()!!.window!!.decorView).filterIsInstance<EditText>().first().setText("xato-parol")
        val first = dialog()
        yes()
        wait("qayta söraş") { dialog() !== first }
        assertTrue("mos kelmadi" in message())

        all(dialog()!!.window!!.decorView).filterIsInstance<EditText>().first().setText(pass)
        yes()
        wait("hisob") { title() == "Faylda 5 ta parol bor" }
        assertTrue("Köçiriladi: 5 ta" in message())
        assertEquals(0, Vault.all().size)
        yes()
        wait("natija") { title() == "5 ta parol köçirildi" }
        assertTrue("öçiring" in message())
        assertEquals(5, Vault.all().size)
    }

    @Test
    fun kopParoldaQidiruv() {
        Vault.merge(ctx, (1..100).map { Cred("i$it", "web:s$it.uz", "s$it.uz", "u$it", "Xk7#pQ2m!vR9a$it", 0) })
        val c = Robolectric.buildActivity(PasswordsActivity::class.java).setup()
        VaultBridge.finish(true)
        fun texts() = all(c.get().findViewById(android.R.id.content)).filterIsInstance<TextView>().filter { it.isShown }
        fun cards() = texts().count { it.text.toString() == "Nusxa" }
        assertEquals(PasswordsActivity.PAGE, cards())
        texts().first { it.text.startsWith("Yana 40") }.performClick()
        assertEquals(80, cards())
        texts().filterIsInstance<EditText>().single().setText("S77")
        assertEquals(1, cards())
        assertTrue(texts().any { it.text.toString() == "s77.uz" })
        c.pause().stop()
        assertEquals(0, cards())
    }
}
