package uz.alifbo.klaviatura

import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ScrollView
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class PasswordsPageTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val strong = "Xk7#pQ2m!vR9aTe4"

    @Before
    fun boshi() {
        VaultCrypto.keys = FakeKeys()
        Vault.wipe(ctx)
        assertEquals(Vault.Open.OPEN, Vault.tryOpen(ctx))
        Vault.remember(ctx, Cred("1", "web:moodle.uz", "moodle.uz", "alisher", "toshkent1", 1))
        Vault.remember(ctx, Cred("2", "uz.click", "Click", "alisher@mail.uz", "toshkent1", 2))
        Vault.remember(ctx, Cred("3", "org.telegram.messenger", "Telegram", "+998 90 123 45 67", strong, 3))
    }

    @After
    fun oxiri() {
        VaultBridge.finish(false)
        Vault.wipe(ctx)
        VaultCrypto.keys = AndroidVaultKeys
    }

    private fun texts(v: View): List<TextView> = when (v) {
        is TextView -> listOf(v)
        is ViewGroup -> (0 until v.childCount).flatMap { texts(v.getChildAt(it)) }
        else -> emptyList()
    }

    private fun page(c: ActivityController<PasswordsActivity>) = texts(c.get().findViewById(android.R.id.content))
    private fun has(c: ActivityController<PasswordsActivity>, s: String) = page(c).any { s in it.text }
    private fun tap(c: ActivityController<PasswordsActivity>, what: String) =
        page(c).first { it.contentDescription?.startsWith(what) == true }.performClick()

    @Test
    fun zaifVaTakrorlanganiAniqlanadi() {
        val items = PasswordHealth.check(Vault.all())
        assertEquals(listOf("Click", "moodle.uz", "Telegram"), items.map { PasswordHealth.name(it.cred) })
        assertEquals(listOf(true, true, false), items.map { it.weak })
        assertEquals(listOf(2, 2, 1), items.map { it.shared })
        assertEquals("3 ta parol: 2 tasi zaif, 2 tasi takrorlangan", PasswordHealth.summary(items))
        // bitta saytdagi ikki login «ikki joy» emas
        val same = listOf(Cred("a", "web:x.uz", "x.uz", "a", strong, 1), Cred("b", "web:x.uz", "x.uz", "b", strong, 1))
        assertFalse(PasswordHealth.check(same).any { it.flagged })
    }

    @Test
    fun qulfsizRoyxatKorinmaydi() {
        val c = Robolectric.buildActivity(PasswordsActivity::class.java).setup()
        assertNotEquals(0, c.get().window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE)
        // ombor klaviatura uçun oçiq, lekin sahifa baribir tasdiq kutadi
        assertTrue(Vault.isOpen)
        assertFalse(has(c, "Click"))
        VaultBridge.finish(false)
        assertFalse(has(c, "Click"))
        c.get().let { page(c).first { t -> t.text == "Oçiş" }.performClick() }
        VaultBridge.finish(true)
        assertTrue(has(c, "Click"))
        assertFalse(has(c, strong))
        // sahifadan çiqib qaytilsa, yana tasdiq kerak
        c.pause().stop().restart().start().resume()
        assertFalse(has(c, "Click"))
    }

    @Test
    fun parolKorinadiVaOziYashirinadi() {
        val c = Robolectric.buildActivity(PasswordsActivity::class.java).setup()
        VaultBridge.finish(true)
        tap(c, "Parolni köriş: Telegram")
        assertTrue(has(c, strong))
        shadowOf(Looper.getMainLooper()).idleFor(PasswordsActivity.SHOW_MS + 100, TimeUnit.MILLISECONDS)
        assertFalse(has(c, strong))

        tap(c, "Paroldan nusxa oliş: Telegram")
        val clip = (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).primaryClip!!
        assertEquals(strong, clip.getItemAt(0).text.toString())
        assertTrue(clip.description.extras.getBoolean("android.content.extra.IS_SENSITIVE"))
    }

    @Test
    fun rasmlar() {
        for ((name, night) in listOf("yorug" to "notnight", "qora" to "night")) {
            org.robolectric.RuntimeEnvironment.setQualifiers("+$night")
            val c = Robolectric.buildActivity(PasswordsActivity::class.java).setup()
            shot(c, "parollar_sahifasi_qulfli_$name")
            VaultBridge.finish(true)
            tap(c, "Parolni köriş: Telegram")
            shot(c, "parollar_sahifasi_$name")
            c.pause().stop().destroy()
        }
    }

    private fun shot(c: ActivityController<PasswordsActivity>, name: String) {
        val scroll = c.get().findViewById<ViewGroup>(android.R.id.content).getChildAt(0) as ScrollView
        val v = scroll.getChildAt(0)
        val w = (411 * ctx.resources.displayMetrics.density).toInt()
        v.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED))
        v.layout(0, 0, v.measuredWidth, v.measuredHeight)
        val bmp = Bitmap.createBitmap(v.measuredWidth, v.measuredHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor((scroll.background as android.graphics.drawable.ColorDrawable).color)
        v.draw(canvas)
        val dir = File("build/screens").apply { mkdirs() }
        FileOutputStream(File(dir, "$name.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
