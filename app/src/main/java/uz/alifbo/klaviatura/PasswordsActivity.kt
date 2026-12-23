package uz.alifbo.klaviatura

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.res.Configuration
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PersistableBundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/**
 * Saqlangan parollar sahifasi: köriş, nusxalaş, öçiriş, zaif va takrorlanganlarini bildiriş.
 * Ombor klaviatura uçun oçiq bölsa ham bu yerga kirişda telefon qulfi har safar söraladi va sahifadan
 * çiqilişi bilan röyxat yaşiriladi. Ekran rasmi olinmaydi.
 */
class PasswordsActivity : Activity() {
    private lateinit var content: LinearLayout
    private lateinit var search: EditText
    private var limit = PAGE
    private var unlocked = false

    /** Hozir körsatilgan parol; bir vaqtda faqat bittasi oçiq turadi. */
    private var shown: String? = null
    private val main = Handler(Looper.getMainLooper())
    private val hide = Runnable {
        shown = null
        render()
    }

    private var pageBg = 0
    private var cardBg = 0
    private var ink = 0
    private var muted = 0
    private var accent = 0
    private var danger = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val night = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        pageBg = if (night) 0xFF0F1114.toInt() else 0xFFF2F3F5.toInt()
        cardBg = if (night) 0xFF1A1D22.toInt() else 0xFFFFFFFF.toInt()
        ink = if (night) 0xFFF1F3F6.toInt() else 0xFF1B1E24.toInt()
        muted = if (night) 0xFF9AA1AE.toInt() else 0xFF6B7280.toInt()
        accent = if (night) 0xFF5B8CFF.toInt() else 0xFF2F6FED.toInt()
        danger = if (night) 0xFFFF7B72.toInt() else 0xFFC62F33.toInt()

        // qidiruv röyxatdan taşqarida: har harfda röyxat qayta tuzilganda kursor yöqolmasin
        search = EditText(this).apply {
            hint = "Qidiruv: sayt, ilova yoki login"
            textSize = 16f
            isSingleLine = true
            setTextColor(ink)
            setHintTextColor(muted)
            background = rounded(cardBg, 12f)
            setPadding(dpi(14), dpi(12), dpi(14), dpi(12))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            imeOptions = EditorInfo.IME_ACTION_SEARCH or EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
            isSaveEnabled = false
            visibility = View.GONE
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) = Unit
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) = Unit
                override fun afterTextChanged(s: Editable?) {
                    limit = PAGE
                    render()
                }
            })
        }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpi(16), dpi(24), dpi(16), dpi(32))
            addView(label("Saqlangan parollar", 24f, ink, bold = true))
            addView(search, top(12))
            addView(content)
            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
            if (Build.VERSION.SDK_INT >= 30) importantForContentCapture = View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS
        }
        setContentView(
            ScrollView(this).apply {
                setBackgroundColor(pageBg)
                addView(page, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            },
        )
        render()
        if (savedInstanceState == null) unlock()
    }

    override fun onStart() {
        super.onStart()
        render()
    }

    override fun onStop() {
        super.onStop()
        main.removeCallbacks(hide)
        unlocked = false
        shown = null
        limit = PAGE
        search.setText("")
        render()
    }

    private fun unlock() {
        if (!VaultCrypto.isDeviceSecure(this)) {
            toast("Avval telefonda ekran qulfini (PIN yoki grafik kalit) qöying")
            return
        }
        VaultBridge.requestUnlock(this) { ok ->
            if (ok && !isFinishing && !isDestroyed) {
                unlocked = openVault()
                render()
            }
        }
    }

    private fun openVault(): Boolean = when (Vault.tryOpen(this)) {
        Vault.Open.OPEN -> true
        Vault.Open.BROKEN -> {
            toast("Ombor oçilmadi. Söz sozlamalarida zaxiradan tiklang.")
            false
        }
        else -> false
    }

    private fun render() {
        content.removeAllViews()
        // uzoq oçiq tursa ombor özi qulflanadi: boş röyxat «parol yöq» bölib körinmasin
        if (unlocked && !Vault.isOpen) unlocked = false
        if (!unlocked) {
            shown = null
            search.visibility = View.GONE
            content.addView(label("Parollarni köriş uçun telefon qulfi (barmoq izi yoki PIN) bilan tasdiqlang.", 14f, muted), top(8))
            content.addView(button("Oçiş", 0xFFFFFFFF.toInt(), accent) { unlock() }, top(16))
            return
        }
        val items = PasswordHealth.check(Vault.all())
        search.visibility = if (items.size > SEARCH_FROM) View.VISIBLE else View.GONE
        if (items.isEmpty()) {
            content.addView(label("Hali parol saqlanmagan.", 14f, muted), top(8))
            return
        }
        content.addView(label(PasswordHealth.summary(items), 14f, muted), top(6))
        val query = search.text.toString().trim().lowercase()
        val match = if (query.isEmpty() || search.visibility == View.GONE) {
            items
        } else {
            items.filter { query in PasswordHealth.name(it.cred).lowercase() || query in it.cred.app || query in it.cred.user.lowercase() }
        }
        if (match.isEmpty()) content.addView(label("Topilmadi.", 14f, muted), top(12))
        for (i in match.take(limit)) content.addView(row(i), top(12))
        if (match.size > limit) {
            content.addView(
                button("Yana ${minOf(PAGE, match.size - limit)} tasini körsatiş", accent, cardBg) {
                    limit += PAGE
                    render()
                },
                top(12),
            )
        }
        if (items.any { it.flagged }) {
            content.addView(
                label(
                    "Zaif yoki takrorlangan parolni öşa ilova yoki saytning özida almaştiring; Söz yangisini eslab qolişni " +
                        "taklif qiladi. Bitta xizmatning ilovasi va saytida parol bir xil bölişi tabiiy.",
                    12f, muted,
                ),
                top(14),
            )
        }
    }

    private fun row(i: PasswordHealth.Item): View {
        val c = i.cred
        val open = shown == c.id
        val name = PasswordHealth.name(c)
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpi(16), dpi(14), dpi(16), dpi(12))
            background = rounded(cardBg, 16f)
        }
        card.addView(label(name, 17f, ink, bold = true))
        card.addView(label(PasswordHealth.kind(c), 12f, muted))
        card.addView(label(c.user.ifEmpty { "(loginsiz)" }, 15f, ink), top(8))
        card.addView(
            label(if (open) c.pass else "••••••••", 17f, ink).apply {
                typeface = Typeface.MONOSPACE
                contentDescription = if (open) null else "Parol yaşirilgan"
            },
            top(4),
        )
        if (i.weak) card.addView(label("Zaif parol: oson topiladi", 13f, danger), top(6))
        if (i.shared > 1) card.addView(label("Bir xil parol ${i.shared} joyda işlatilgan", 13f, danger), top(if (i.weak) 2 else 6))

        val buttons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun add(text: String, color: Int, what: String, last: Boolean = false, onClick: () -> Unit) = buttons.addView(
            button(text, color, pageBg, onClick).apply { contentDescription = "$what: $name, ${c.user}" },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { if (!last) marginEnd = dpi(8) },
        )
        add(if (open) "Yaşiriş" else "Köriş", accent, if (open) "Parolni yaşiriş" else "Parolni köriş") { reveal(c) }
        add("Nusxa", accent, "Paroldan nusxa oliş") { copy(c) }
        add("Öçiriş", danger, "Parolni öçiriş", last = true) { askDelete(c) }
        card.addView(buttons, top(10))
        return card
    }

    private fun reveal(c: Cred) {
        main.removeCallbacks(hide)
        shown = if (shown == c.id) null else c.id
        if (shown != null) main.postDelayed(hide, SHOW_MS)
        render()
    }

    /** «Maxfiy» belgisi bilan: Söz'ning bufer tarixiga tuşmaydi, Android 13+ matnini ekranda körsatmaydi. */
    private fun copy(c: Cred) {
        val clip = ClipData.newPlainText("Parol", c.pass)
        clip.description.extras = PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
        try {
            (getSystemService(CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(clip)
            toast("Parol nusxalandi. Söz uni bufer tarixiga yozmaydi.")
        } catch (t: Throwable) {
            toast("Nusxa olinmadi")
        }
    }

    private fun askDelete(c: Cred) {
        AlertDialog.Builder(this)
            .setTitle("Parol öçirilsinmi?")
            .setMessage("${PasswordHealth.name(c)}: ${c.user.ifEmpty { "loginsiz" }}. Buni qaytarib bölmaydi.")
            .setPositiveButton("Öçiriş") { _, _ ->
                // yopiq ombordan öçirilmaydi: jimgina «öçdi» deb körsatilmasin
                val ok = unlocked && Vault.isOpen && try {
                    Vault.delete(this, c.id)
                    true
                } catch (t: Throwable) {
                    false
                }
                toast(if (ok) "Parol öçirildi" else "Öçirilmadi. Qaytadan oçib, urinib köring.")
                render()
            }
            .setNegativeButton("Bekor qiliş", null)
            .show()
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()

    private fun dpi(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun top(dp: Int) =
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dpi(dp) }

    private fun rounded(color: Int, radiusDp: Float) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radiusDp * resources.displayMetrics.density
    }

    private fun label(s: String, sp: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s
        textSize = sp
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun button(text: String, color: Int, bg: Int, onClick: () -> Unit) = TextView(this).apply {
        this.text = text
        textSize = 15f
        setTextColor(color)
        gravity = Gravity.CENTER
        minHeight = dpi(48)
        setPadding(dpi(8), dpi(8), dpi(8), dpi(8))
        background = rounded(bg, 12f)
        setOnClickListener { onClick() }
    }

    companion object {
        const val SHOW_MS = 30_000L
        const val PAGE = 40
        const val SEARCH_FROM = 8
    }
}
