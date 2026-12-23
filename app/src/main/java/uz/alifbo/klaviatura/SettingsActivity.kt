package uz.alifbo.klaviatura

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.autofill.AutofillManager
import android.view.inputmethod.InputMethodManager
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.io.File

/** Sozlamalar ekrani: yoqish bosqichlari, jonli ko'rinish, tema, o'lchamlar, tillar. Hech qanday tarmoq ishlatmaydi. */
class SettingsActivity : Activity() {

    private lateinit var prefs: Prefs
    private lateinit var content: LinearLayout
    private lateinit var preview: KeyboardView
    private lateinit var previewBox: FrameLayout
    private lateinit var step1Status: TextView
    private lateinit var step2Status: TextView
    private lateinit var customBox: LinearLayout
    private val themeTiles = ArrayList<Pair<Int, ThemeSwatch>>()
    private val langButtons = ArrayList<TextView>()
    private val layoutButtons = ArrayList<TextView>()
    private var previewLang: Lang = Lang.UZ

    // ovozli kiritiş
    private lateinit var voiceStatus: TextView
    private lateinit var voiceDelete: View
    private lateinit var voiceRestore: View

    // parollar
    private lateinit var vaultStatus: TextView
    private lateinit var autofillStatus: TextView

    private var pageBg = 0
    private var cardBg = 0
    private var ink = 0
    private var muted = 0
    private var accent = 0xFF2F6FED.toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        previewLang = prefs.enabledLangs().first()

        val night = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        pageBg = if (night) 0xFF0F1114.toInt() else 0xFFF2F3F5.toInt()
        cardBg = if (night) 0xFF1A1D22.toInt() else 0xFFFFFFFF.toInt()
        ink = if (night) 0xFFF1F3F6.toInt() else 0xFF1B1E24.toInt()
        muted = if (night) 0xFF9AA1AE.toInt() else 0xFF6B7280.toInt()
        accent = if (night) 0xFF5B8CFF.toInt() else 0xFF2F6FED.toInt()

        val scroll = ScrollView(this)
        scroll.setBackgroundColor(pageBg)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpi(16), dpi(24), dpi(16), dpi(32))
        }
        scroll.addView(content, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        setContentView(scroll)

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(ImageView(this).apply { setImageResource(R.mipmap.ic_launcher) }, LinearLayout.LayoutParams(dpi(56), dpi(56)))
        val titles = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titles.addView(label(getString(R.string.app_name), 28f, ink, bold = true))
        titles.addView(label("Yangi özbek alifbosi uçun aqlli klaviatura", 14f, muted))
        header.addView(titles, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = dpi(14)
        })
        content.addView(header)

        buildSetupCard()
        buildTryCard()
        buildPreviewCard()
        buildThemeCard()
        buildSizeCard()
        buildOptionsCard()
        buildTypingCard()
        buildPredictCard()
        buildClipboardCard()
        buildTranslateCard()
        buildVoiceCard()
        buildVaultCard()
        buildLangCard()
        buildSourcesCard()

        val foot = label(
            "Söz internetga ulanmaydi (bunday ruxsati ham yöq). Yozganlaringiz, örganilgan sözlar, bufer va " +
                "parollar faqat telefoningizda qoladi.",
            12f, muted,
        )
        content.addView(foot, lp().apply { topMargin = dpi(20) })

        refreshPreview()
    }

    override fun onResume() {
        super.onResume()
        refreshSetupStatus()
        refreshVaultCard()
    }

    // ---------------------------------------------------------------- bo'limlar

    private fun buildSetupCard() {
        val c = card("Yoqiş")
        step1Status = label("", 13f, muted)
        c.addView(label("1. Klaviaturani yoqing", 16f, ink))
        c.addView(step1Status)
        c.addView(pill("Sozlamalarni oçing") {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }, lp().apply { topMargin = dpi(8) })

        step2Status = label("", 13f, muted)
        c.addView(label("2. Klaviaturani tanlang", 16f, ink), lp().apply { topMargin = dpi(16) })
        c.addView(step2Status)
        c.addView(pill("Klaviaturani almaştiriş") {
            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
        }, lp().apply { topMargin = dpi(8) })
    }

    private fun buildTryCard() {
        val c = card("Sinab köring")
        val edit = EditText(this).apply {
            hint = "Bu yerga yozib köring…"
            setHintTextColor(muted)
            setTextColor(ink)
            textSize = 17f
            minLines = 3
            gravity = Gravity.TOP
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        }
        c.addView(edit)
    }

    private fun buildPreviewCard() {
        val c = card("Körinişi")
        val chips = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (l in Lang.entries) {
            val b = chip(l.short) {
                previewLang = l
                refreshPreview()
            }
            langButtons.add(b)
            chips.addView(b, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dpi(6)
            })
        }
        c.addView(chips)

        preview = KeyboardView(this)
        previewBox = FrameLayout(this)
        previewBox.addView(preview, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        previewBox.clipToOutline = true
        c.addView(previewBox, lp().apply { topMargin = dpi(10) })

        // o'zbek lotin maketi: QWERTY, "Tezkor" (ikki barmoq) yoki "Bir qo'l" (o'ng bosh barmoq)
        c.addView(label("Özbek maketi", 15f, ink), lp().apply { topMargin = dpi(14) })
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val names = listOf("QWERTY", "Tezkor", "Bir qöl")
        names.forEachIndexed { i, name ->
            val b = chip(name) {
                prefs.uzLayout = i
                previewLang = Lang.UZ
                refreshPreview()
            }
            layoutButtons.add(b)
            row.addView(b, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                if (i < names.size - 1) marginEnd = dpi(6)
            })
        }
        c.addView(row, lp().apply { topMargin = dpi(6) })
        c.addView(
            label(
                "Ikkala maket özbek matnlaridagi harf çastotasi bölyiça hisoblangan. Tezkor — ikki baş barmoq " +
                    "uçun: unlilar chap, undoşlar ö'ngda, barmoqlar navbatma-navbat bosadi (QWERTY'dan ~34% tez). " +
                    "Bir qöl — faqat ö'ng baş barmoq uçun: tez-tez keladigan harflar markazda yonma-yon " +
                    "(QWERTY'dan ~17% tez). Könikiş uçun bir necha hafta kerak.",
                12f, muted,
            ),
            lp().apply { topMargin = dpi(6) },
        )
    }

    private fun buildThemeCard() {
        val c = card("Rang mavzusi")
        // 3 ustunli to'r: har katakda kichik klaviatura ko'rinishi va nomi
        var row: LinearLayout? = null
        Themes.choices.forEachIndexed { i, (mode, name) ->
            if (i % 3 == 0) {
                row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                c.addView(row, lp().apply { if (i > 0) topMargin = dpi(10) })
            }
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setOnClickListener {
                    prefs.themeMode = mode
                    customBox.visibility = if (mode == 3) View.VISIBLE else View.GONE
                    refreshPreview()
                }
            }
            val swatch = ThemeSwatch(this).apply { ring = accent }
            tile.addView(swatch, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dpi(64)))
            tile.addView(label(name, 13f, ink).apply { gravity = Gravity.CENTER }, lp().apply { topMargin = dpi(4) })
            themeTiles.add(mode to swatch)
            row?.addView(tile, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                if (i % 3 != 2) marginEnd = dpi(10)
            })
        }

        customBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = if (prefs.themeMode == 3) View.VISIBLE else View.GONE
        }
        c.addView(customBox, lp().apply { topMargin = dpi(8) })
        colorRow(customBox, "Fon", { prefs.colorBg }, { prefs.colorBg = it })
        colorRow(customBox, "Tugma", { prefs.colorKey }, { prefs.colorKey = it })
        colorRow(customBox, "Matn", { prefs.colorText }, { prefs.colorText = it })
        colorRow(customBox, "Urğu (Enter tugmasi)", { prefs.colorAccent }, { prefs.colorAccent = it })
    }

    private fun buildSizeCard() {
        val c = card("Ölçamlar")
        slider(c, "Tugma balandligi", 40, 68, prefs.keyHeightDp, " dp") { prefs.keyHeightDp = it }
        slider(c, "Harf hajmi", 80, 130, prefs.textScalePct, "%") { prefs.textScalePct = it }
        slider(c, "Yumaloqlik", 0, 16, prefs.cornerDp, " dp") { prefs.cornerDp = it }
    }

    private fun buildOptionsCard() {
        val c = card("Boşqa")
        switchRow(c, "Tebraniş", prefs.haptic) { prefs.haptic = it }
        switchRow(c, "Tugma tovuşi", prefs.sound) { prefs.sound = it }
        switchRow(c, "Maxsus harflar alohida tugmada (ö ş ğ · ў қ ғ ҳ)", prefs.separateLetters) { prefs.separateLetters = it }
        c.addView(
            label(
                "Öçiq bölsa: ş s içida, ğ g içida, ö o içida; kirillda ў у, қ к, ғ г, ҳ х içida " +
                    "(bosib turing yoki yuqoriga suring). «Eski yozuvdan yordam» yoqiq bölsa, «куп» yozsangiz «кўп» taklif qilinadi.",
                13f,
                muted,
            ),
        )
        switchRow(c, "Raqam qatori", prefs.numberRow) { prefs.numberRow = it }
        switchRow(c, "Tugmalarda raqam körsatkiçi", prefs.showHints) { prefs.showHints = it }
    }

    private fun buildTypingCard() {
        val c = card("Yoziş")
        switchRow(c, "Gap boşida katta harf", prefs.autoCap) { prefs.autoCap = it }
        switchRow(c, "Tinişdan keyin probel", prefs.autoSpace) { prefs.autoSpace = it }
        switchRow(c, "Ikki probel — nuqta", prefs.doubleSpacePeriod) { prefs.doubleSpacePeriod = it }
        c.addView(
            label(
                "Söz ortidan . , ! ? ; : qöyilsa, probel özi qöyiladi; yana probel bossangiz, ikkinçisi qöşilmaydi. " +
                    "Raqamlarda (3.14, 1,5, 10:30), havola va emaillarda probel qöyilmaydi. " +
                    "Gap tugagaç (. ! ? dan keyin), yangi qatorda va maydon boşida birinçi harf katta bölib çiqadi. " +
                    "Probelni tez ikki marta bossangiz — nuqta va probel.",
                12f, muted,
            ),
        )
    }

    private fun buildPredictCard() {
        val c = card("Söz tahmini")
        switchRow(c, "Tahmin qatori", prefs.predict) { prefs.predict = it }
        switchRow(c, "Şaxsiy örganiş", prefs.learn) { prefs.learn = it }
        switchRow(c, "Avtomatik tuzatiş", prefs.autoCorrect) { prefs.autoCorrect = it }
        c.addView(
            label(
                "Probel yoki tinish belgisi bosilganda xato yozilgan söz tuzatiladi (masalan yaxsi → yaxşi, " +
                    "shahar → şahar). Darhol orqaga öçiriş tugmasini bossangiz, yozganingiz qaytadi.",
                12f, muted,
            ),
        )
        switchRow(c, "Eski yozuvdan yordam", prefs.oldSpellingHelp) { prefs.oldSpellingHelp = it }
        c.addView(
            label(
                "Yangi alifboga könikkunça: «s» yozsangiz «ş» bilan boşlanadigan sözlar ham taklif qilinadi " +
                    "(o → ö, g → ğ ham), eski odat bilan yozilgan sh, oʼ, gʼ esa ş, ö, ğ deb tuşuniladi. " +
                    "Kirillda ham: у → ў, к → қ, г → ғ, х → ҳ.",
                12f, muted,
            ),
        )
        c.addView(
            label(
                "Örganilgan sözlar faqat telefoningizda saqlanadi. Parol, email va havola " +
                    "maydonlarida klaviatura heç narsa örganmaydi va taklif körsatmaydi.",
                12f, muted,
            ),
            lp().apply { topMargin = dpi(6) },
        )
        c.addView(pill("Örganilgan sözlarni öçiriş") { clearLearned() }, lp().apply { topMargin = dpi(10) })
    }

    private fun clearLearned() {
        for (l in Lang.entries) File(filesDir, "personal_${l.id}.txt").delete()
        prefs.personalEpoch = prefs.personalEpoch + 1
        Toast.makeText(this, "Örganilgan sözlar öçirildi", Toast.LENGTH_SHORT).show()
    }

    private fun buildLangCard() {
        val c = card("Tillar")
        val enabled = prefs.enabledLangs().toMutableList()
        for (l in Lang.entries) {
            val cb = CheckBox(this).apply {
                text = l.title
                setTextColor(ink)
                textSize = 15f
                isChecked = l in enabled
            }
            cb.setOnCheckedChangeListener { _, checked ->
                if (checked) {
                    if (l !in enabled) enabled.add(l)
                } else if (enabled.size > 1) {
                    enabled.remove(l)
                } else {
                    cb.isChecked = true
                }
                prefs.setEnabledLangs(Lang.entries.filter { it in enabled })
            }
            c.addView(cb)
        }
    }

    private fun buildClipboardCard() {
        val c = card("Bufer")
        switchRow(c, "Nusxalar tarixini saqlaş", prefs.clipboardHistory) { prefs.clipboardHistory = it }
        c.addView(label("Qadalmagan nusxalar saqlanadigan muddat", 15f, ink), lp().apply { topMargin = dpi(12) })
        val ttlRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val ttlChips = ArrayList<TextView>()
        val ttlChoices = Prefs.CLIP_TTL_CHOICES
        ttlChoices.forEachIndexed { i, hours ->
            val b = chip("$hours soat") {
                prefs.clipboardTtlHours = hours
                ttlChips.forEachIndexed { j, other -> styleChip(other, ttlChoices[j] == hours) }
            }
            styleChip(b, hours == prefs.clipboardTtlHours)
            ttlChips.add(b)
            ttlRow.addView(b, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                if (i < ttlChoices.size - 1) marginEnd = dpi(6)
            })
        }
        c.addView(ttlRow, lp().apply { topMargin = dpi(6) })
        c.addView(
            label(
                "Nusxa olingan har bir matn şu yerda saqlanadi: eng yangisi tepada. Qadalmagan nusxalar " +
                    "yuqoridagi muddatdan keyin o'zi öçadi; qadalganlar (☆) qoladi. Tahmin qatoridagi 📋 tugmasi " +
                    "tarixni oçadi; ☆ — qadab qö'yiş, ✕ — öçiriş. Yangi nusxa 15 daqiqa davomida yozişdan oldin " +
                    "qatorda taklif qilinadi. Parol menejerlari maxfiy deb belgilagan nusxalar, 4–8 xonali kodlar " +
                    "(SMS tasdiq kodi) va bank karta raqamlari umuman saqlanmaydi. Parol va PIN maydonlarida taklif " +
                    "qilinmaydi. Tarix faqat telefonda.",
                12f, muted,
            ),
            lp().apply { topMargin = dpi(6) },
        )
        c.addView(pill("Bufer tarixini öçiriş") { clearClipboard() }, lp().apply { topMargin = dpi(10) })
    }

    private fun clearClipboard() {
        File(filesDir, "clipboard.txt").delete()
        prefs.clipboardEpoch = prefs.clipboardEpoch + 1
        Toast.makeText(this, "Bufer tarixi öçirildi", Toast.LENGTH_SHORT).show()
    }

    // ---------------------------------------------------------------- yozuv almaştiriş va tarjima

    private fun buildTranslateCard() {
        val c = card("Yozuv almaştiriş va tarjima")
        c.addView(
            label(
                "Tahmin qatoridagi «A文» tugmasi klaviatura içida qator oçadi: yozasiz yoki 📋 bilan buferdagi " +
                    "matnni qöyasiz, ➤ bosasiz — natija maydonga yoziladi. «Özbek» va «Ўзбек» maqsadlari " +
                    "yozuvni (kirill, yangi alifbo, eski imlo) telefonning özida almaştiradi.",
                12f, muted,
            ),
        )
        c.addView(
            label(
                "«Tarjimon ↗» maqsadi matnni telefoningizdagi Google Tarjimon (yoki boşqa tarjima) ilovasiga " +
                    "uzatadi va qaytgan natijani maydonga qöyadi. Klaviaturaning özi internetga ulanmaydi: matn " +
                    "faqat siz ➤ bosganingizda oşa ilovaga ketadi. Natija avtomatik qaytmasa, uni nusxalang — " +
                    "bufer uni ilib oladi va qatorda taklif qiladi.",
                12f, muted,
            ),
            lp().apply { topMargin = dpi(8) },
        )
        val installed = TranslateBridge.isGoogleTranslateInstalled(packageManager)
        c.addView(
            label(if (installed) "✓ Google Tarjimon örnatilgan" else "Google Tarjimon örnatilmagan", 13f, if (installed) accent else muted),
            lp().apply { topMargin = dpi(8) },
        )
        if (!installed) {
            c.addView(pill("Google Tarjimonni örnatiş") { TranslateBridge.openStore(this) }, lp().apply { topMargin = dpi(8) })
        }
    }

    private fun buildVaultCard() {
        val c = card("Parollar")
        vaultStatus = label("", 13f, muted)
        c.addView(vaultStatus)
        c.addView(
            pill("Saqlangan parollarni köriş") { startActivity(Intent(this, PasswordsActivity::class.java)) },
            lp().apply { topMargin = dpi(8) },
        )
        switchRow(c, "Parolni eslab qolişni taklif qiliş", prefs.vaultAutoSave) { prefs.vaultAutoSave = it }
        switchRow(c, "Kuçli parol taklifi", prefs.vaultSuggest) { prefs.vaultSuggest = it }
        c.addView(
            label(
                "Ilovada parol yozganingizda qatorda «Eslab qoliş» çiqadi: bossangiz, Söz login va parolni şifrlab " +
                    "saqlaydi. Keyingi safar parol maydonida qatorda 🔑 çiqadi — bosilsa, telefon " +
                    "qulfi (barmoq izi yoki PIN) bilan tasdiqlab töldirasiz. Zaif parol yozsangiz yoki yangi parol " +
                    "maydonida, qatorda kuçli parol taklif qilinadi. Parollar telefonning himoyalangan qismidagi " +
                    "kalit bilan şifrlanadi va heç qaçon internetga çiqmaydi.",
                12f, muted,
            ),
            lp().apply { topMargin = dpi(6) },
        )
        c.addView(
            label(
                "Diqqat: telefonda ekran qulfini butunlay öçirsangiz, Android ombor kalitini ham öçiradi. " +
                    "Şuning uçun vaqti-vaqti bilan zaxira nusxa oling (bosh parol bilan şifrlanadi).",
                12f, muted,
            ),
            lp().apply { topMargin = dpi(6) },
        )
        c.addView(label("Brauzerdagi parollar", 15f, ink, bold = true), lp().apply { topMargin = dpi(14) })
        autofillStatus = label("", 13f, muted)
        c.addView(autofillStatus, lp().apply { topMargin = dpi(4) })
        c.addView(
            label(
                "Yoqilsa, Söz sayt manzilini Android'dan oladi: har sayt paroli alohida saqlanadi va faqat öşa saytda " +
                    "taklif qilinadi. Telefonda bunday xizmat odatda bitta böladi: Söz tanlansa, hozirgisi (Google, " +
                    "Yandex) öçadi, undagi parollar öz joyida qoladi. Chrome'da yana bitta sozlama kerak bölişi " +
                    "mumkin: Sozlamalar → Avtotöldiriş xizmatlari → boşqa xizmat.",
                12f, muted,
            ),
            lp().apply { topMargin = dpi(4) },
        )
        c.addView(pill("Söz'ni avtotöldirişga tanlaş") { chooseAutofill() }, lp().apply { topMargin = dpi(8) })
        c.addView(pill("Zaxira nusxa oliş") { exportVault() }, lp().apply { topMargin = dpi(18) })
        c.addView(pill("Zaxiradan tiklaş") { importVault() }, lp().apply { topMargin = dpi(8) })
        c.addView(pill("Boşqa menejerdan köçiriş (Yandex, Chrome)") { importForeign() }, lp().apply { topMargin = dpi(8) })
        c.addView(pill("Hamma parollarni öçiriş") { wipeVault() }, lp().apply { topMargin = dpi(8) })
        refreshVaultCard()
    }

    private fun chooseAutofill() {
        try {
            startActivity(Intent(Settings.ACTION_REQUEST_SET_AUTOFILL_SERVICE, Uri.parse("package:$packageName")))
        } catch (t: Throwable) {
            toastLong("Bu telefonda avtotöldiriş sozlamasi oçilmadi")
        }
    }

    private fun autofillOn(): Boolean = try {
        getSystemService(AutofillManager::class.java)?.hasEnabledAutofillServices() == true
    } catch (t: Throwable) {
        false
    }

    private fun refreshVaultCard() {
        if (!::vaultStatus.isInitialized) return
        autofillStatus.text = if (autofillOn()) "✓ Yoqilgan" else "Öçiq: brauzerda parol saqlanmaydi"
        vaultStatus.text = if (!VaultCrypto.isDeviceSecure(this)) {
            "⚠ Telefonda ekran qulfi yöq: parollarni saqlaş uçun avval PIN yoki grafik kalit qöying."
        } else {
            "${Vault.count(this)} ta kiriş saqlangan (şifrlangan)"
        }
    }

    /** Ombor ochiq bo'lsa [action]; bo'lmasa telefon qulfini so'raydi. */
    private fun withOpenVault(action: () -> Unit) {
        when (Vault.tryOpen(this)) {
            Vault.Open.OPEN -> action()
            Vault.Open.NEED_AUTH -> VaultBridge.requestUnlock(this) { ok ->
                if (ok && Vault.tryOpen(this) == Vault.Open.OPEN) action()
            }
            Vault.Open.NO_LOCK -> Toast.makeText(this, "Avval telefonda ekran qulfini qöying", Toast.LENGTH_LONG).show()
            Vault.Open.BROKEN -> Toast.makeText(this, "Ombor oçilmadi: zaxiradan tiklang. Zaxira bölmasa, «Hamma parollarni öçiriş» ni bosing.", Toast.LENGTH_LONG).show()
        }
    }

    private fun askPassphrase(confirm: Boolean, onOk: (CharArray) -> Unit) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpi(20), dpi(8), dpi(20), 0)
        }
        fun field(h: String) = EditText(this).apply {
            hint = h
            isSingleLine = true
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val p1 = field("Bosh parol (kamida 8 belgi)")
        val p2 = field("Bosh parolni takrorlang")
        box.addView(p1)
        if (confirm) box.addView(p2)
        AlertDialog.Builder(this)
            .setTitle(if (confirm) "Zaxira uçun bosh parol" else "Zaxira bosh paroli")
            .setMessage(if (confirm) "Bu parolni unutsangiz, zaxirani oçib bölmaydi." else null)
            .setView(box)
            .setPositiveButton("Davom etiş") { _, _ ->
                val a = p1.text.toString()
                if (a.length < 8) {
                    Toast.makeText(this, "Bosh parol kamida 8 belgi bölsin", Toast.LENGTH_SHORT).show()
                } else if (confirm && a != p2.text.toString()) {
                    Toast.makeText(this, "Parollar mos kelmadi", Toast.LENGTH_SHORT).show()
                } else {
                    onOk(a.toCharArray())
                }
            }
            .setNegativeButton("Bekor qiliş", null)
            .show()
    }

    private fun exportVault() {
        withOpenVault {
            askPassphrase(confirm = true) { pass ->
                Thread {
                    val blob = try {
                        Vault.exportBlob(pass)
                    } catch (t: Throwable) {
                        null
                    } finally {
                        pass.fill(' ')
                    }
                    runOnUiThread {
                        if (blob == null) {
                            Toast.makeText(this, "Zaxira tayyorlanmadi", Toast.LENGTH_SHORT).show()
                        } else {
                            pendingExport = blob
                            val i = Intent(Intent.ACTION_CREATE_DOCUMENT)
                                .addCategory(Intent.CATEGORY_OPENABLE)
                                .setType("application/octet-stream")
                                .putExtra(Intent.EXTRA_TITLE, "soz-parollar.szp")
                            try {
                                startActivityForResult(i, REQ_EXPORT)
                            } catch (t: Throwable) {
                                pendingExport = null
                                Toast.makeText(this, "Fayl oynasi oçilmadi", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }.start()
            }
        }
    }

    private fun importVault() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
        try {
            startActivityForResult(i, REQ_IMPORT)
        } catch (t: Throwable) {
            Toast.makeText(this, "Fayl oynasi oçilmadi", Toast.LENGTH_SHORT).show()
        }
    }

    /** Zaxirani yozadi va qayta öqib soliştiradi: çala fayl «saqlandi» deyilmaydi. */
    private fun writeBackup(uri: Uri, blob: ByteArray): Boolean {
        try {
            contentResolver.openOutputStream(uri, "wt")!!.use { it.write(blob) }
        } catch (t: Throwable) {
            return false
        }
        val back = try {
            contentResolver.openInputStream(uri)?.use { it.readBytes() }
        } catch (t: Throwable) {
            null // bulutdagi papka darhol öqitmasligi mumkin; yoziş xatosiz ötgan
        }
        return back == null || back.contentEquals(blob)
    }

    private fun toastLong(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()

    /**
     * Zaxiradagi kirişlarni omborga qöşadi. Ombor avval oçiladi: oçilmaydigan omborga yozilgan parol
     * hech qaçon öqilmaydi. [asked] — qulf söralgan, [fresh] — yangi ombor boşlangan: ikkinçi marta söralmaydi.
     */
    private fun restore(items: List<Cred>, asked: Boolean = false, fresh: Boolean = false) {
        if (isFinishing || isDestroyed) return
        when (Vault.tryOpen(this)) {
            Vault.Open.OPEN -> {
                val n = try {
                    Vault.merge(this, items)
                } catch (t: Throwable) {
                    -1
                }
                refreshVaultCard()
                toastLong(
                    when (n) {
                        -1 -> "Tiklab bölmadi: ombor yozilmadi"
                        0 -> "Zaxiradagi ${items.size} ta kiriş omborda bor ekan, hech narsa özgarmadi"
                        else -> "Zaxiradagi ${items.size} ta kirişdan $n tasi tiklandi"
                    },
                )
            }
            Vault.Open.NEED_AUTH -> if (asked) {
                toastLong("Ombor oçilmadi, parollar tiklanmadi")
            } else {
                VaultBridge.requestUnlock(this) { ok ->
                    if (ok) restore(items, asked = true, fresh = fresh) else toastLong("Tasdiqlanmadi, parollar tiklanmadi")
                }
            }
            Vault.Open.NO_LOCK -> toastLong("Avval telefonda ekran qulfini qöying")
            Vault.Open.BROKEN -> if (fresh) toastLong("Ombor oçilmadi, parollar tiklanmadi") else askFresh(items)
        }
    }

    private fun askFresh(items: List<Cred>) {
        AlertDialog.Builder(this)
            .setTitle("Yangi ombor oçilsinmi?")
            .setMessage(
                "Hozirgi ombor oçilmayapti. Söz yangi ombor oçib, zaxiradagi ${items.size} ta kirişni tiklaydi. " +
                    "Zaxira olingandan keyin saqlangan parollar qaytmasligi mumkin.",
            )
            .setPositiveButton("Yangi ombor") { _, _ ->
                try {
                    Vault.startFresh(this)
                    restore(items, fresh = true)
                } catch (e: VaultCrypto.NoScreenLock) {
                    toastLong("Avval telefonda ekran qulfini qöying")
                } catch (t: Throwable) {
                    toastLong("Yangi ombor oçilmadi")
                }
            }
            .setNegativeButton("Bekor qiliş", null)
            .show()
    }

    private fun importForeign() {
        AlertDialog.Builder(this)
            .setTitle("Parollarni köçiriş")
            .setMessage(
                "Yandex Brauzer yoki Chrome'dan çiqarilgan faylni tanlang: parolli arxiv (zip) yoki jadval (csv). " +
                    "Fayl faqat şu telefonda öqiladi. Söz'da allaqaçon saqlangan parollar almaştirilmaydi.",
            )
            .setPositiveButton("Fayl tanlaş") { _, _ ->
                val i = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
                try {
                    startActivityForResult(i, REQ_FOREIGN)
                } catch (t: Throwable) {
                    toastLong("Fayl oynasi oçilmadi")
                }
            }
            .setNegativeButton("Bekor qiliş", null)
            .show()
    }

    /** Tanlangan fayl: arxiv qulflangan bölsa parolini söraydi, keyin jadvalni öqiydi. */
    private fun readForeign(bytes: ByteArray) {
        if (!LockedZip.looksLikeZip(bytes)) {
            parseForeign { bytes }
            return
        }
        val zip: LockedZip
        val entry: LockedZip.Entry
        try {
            zip = LockedZip(bytes)
            entry = PasswordImport.pick(zip)
        } catch (e: Exception) {
            toastLong(e.message ?: "Fayl öqilmadi")
            return
        }
        if (entry.locked) askArchivePassword(zip, entry) else parseForeign { zip.read(entry, CharArray(0)) }
    }

    private fun askArchivePassword(zip: LockedZip, entry: LockedZip.Entry, wrong: Boolean = false) {
        if (isFinishing || isDestroyed) return
        val field = EditText(this).apply {
            hint = "Arxiv paroli"
            isSingleLine = true
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val box = FrameLayout(this).apply {
            setPadding(dpi(20), dpi(8), dpi(20), 0)
            addView(field)
        }
        AlertDialog.Builder(this)
            .setTitle("Arxiv qulflangan")
            .setMessage(if (wrong) "Parol mos kelmadi. Qaytadan yozing." else "Eksport paytida özingiz qöygan parolni yozing.")
            .setView(box)
            .setPositiveButton("Oçiş") { _, _ ->
                val pass = field.text.toString().toCharArray()
                parseForeign({ askArchivePassword(zip, entry, wrong = true) }) {
                    try {
                        zip.read(entry, pass)
                    } finally {
                        pass.fill(' ')
                    }
                }
            }
            .setNegativeButton("Bekor qiliş", null)
            .show()
    }

    private fun parseForeign(onWrongPassword: () -> Unit = {}, load: () -> ByteArray) {
        Thread {
            var table: PasswordImport.Table? = null
            val error = try {
                val plain = load()
                table = PasswordImport.parse(PasswordImport.decode(plain), Vault::newId, ::appName)
                plain.fill(0)
                null
            } catch (e: Exception) {
                e
            }
            runOnUiThread {
                val t = table
                when {
                    isFinishing || isDestroyed -> Unit
                    error is LockedZip.WrongPassword -> onWrongPassword()
                    error is LockedZip.Broken || error is PasswordImport.NotPasswords -> toastLong(error.message!!)
                    t == null -> toastLong("Fayl öqilmadi")
                    t.items.isEmpty() -> toastLong("Faylda köçiriladigan parol yöq")
                    else -> withOpenVault { confirmForeign(t) }
                }
            }
        }.start()
    }

    private fun appName(pkg: String): String? = try {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
    } catch (e: PackageManager.NameNotFoundException) {
        null
    }

    private fun confirmForeign(t: PasswordImport.Table) {
        val plan = PasswordImport.plan(t.items, Vault.all())
        val lines = listOfNotNull(
            "Köçiriladi: ${plan.fresh.size} ta",
            "Söz'da bor: ${plan.same} ta".takeIf { plan.same > 0 },
            "Söz'da boşqa parol bilan saqlangan: ${plan.kept} ta, Söz'dagisi qoladi".takeIf { plan.kept > 0 },
            "Bitta login uçun ikki xil parol: ${t.clashes} ta, fayldagi oxirgisi olindi".takeIf { t.clashes > 0 },
            "Manzili yoki paroli yöq, ötkazib yuborildi: ${t.skipped} ta".takeIf { t.skipped > 0 },
        ).joinToString("\n")
        val b = AlertDialog.Builder(this).setTitle("Faylda ${t.items.size} ta parol bor").setMessage(lines)
        if (plan.fresh.isEmpty()) {
            b.setPositiveButton("Yopiş", null)
        } else {
            b.setPositiveButton("Köçiriş") { _, _ -> saveForeign(plan.fresh) }.setNegativeButton("Bekor qiliş", null)
        }
        b.show()
    }

    private fun saveForeign(items: List<Cred>) {
        toastLong("Köçirilmoqda…")
        val app = applicationContext
        // yuzlab kiriş uçun körsatkiç hisoblaş bir neça soniya oladi
        Thread {
            val n = try {
                Vault.merge(app, items)
            } catch (t: Throwable) {
                -1
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                refreshVaultCard()
                AlertDialog.Builder(this)
                    .setTitle(if (n < 0) "Parollar köçirilmadi" else "$n ta parol köçirildi")
                    .setMessage(
                        if (n < 0) {
                            "Ombor yopilib qolgan yoki yozilmadi. Qaytadan urinib köring."
                        } else {
                            "Endi eksport faylini telefondan, «Yuklanganlar» va savatdan ham öçiring: unda hamma parolingiz bor." +
                                if (autofillOn()) "" else "\n\nSaytlarda taklif qilinişi uçun «Söz'ni avtotöldirişga tanlaş» ni bosing."
                        },
                    )
                    .setPositiveButton("Yaxşi", null)
                    .show()
            }
        }.start()
    }

    /** Faylni xotiraga oladi; [max] dan katta yoki öqilmasa null. */
    private fun readLimited(uri: Uri, max: Int): ByteArray? = try {
        contentResolver.openInputStream(uri)?.use { s ->
            val out = java.io.ByteArrayOutputStream()
            val buf = ByteArray(16_384)
            while (out.size() <= max) {
                val n = s.read(buf)
                if (n < 0) break
                out.write(buf, 0, n)
            }
            out.toByteArray().takeIf { it.size <= max }
        }
    } catch (t: Throwable) {
        null
    }

    private fun wipeVault() {
        AlertDialog.Builder(this)
            .setTitle("Hamma parollar öçirilsinmi?")
            .setMessage("Saqlangan barça kirişlar va ularning kaliti butunlay öçiriladi. Buni qaytarib bölmaydi.")
            .setPositiveButton("Öçiriş") { _, _ ->
                Vault.wipe(this)
                refreshVaultCard()
                Toast.makeText(this, "Parollar öçirildi", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Bekor qiliş", null)
            .show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data
        when (requestCode) {
            REQ_VOICE -> if (resultCode == RESULT_OK && data != null) importVoiceModel(data)
            REQ_EXPORT -> {
                val blob = pendingExport
                pendingExport = null
                if (resultCode != RESULT_OK || uri == null) return
                val ok = blob != null && writeBackup(uri, blob)
                if (!ok) {
                    try {
                        DocumentsContract.deleteDocument(contentResolver, uri)
                    } catch (t: Throwable) {
                        // fayl qolsa ham, quyida zaxira olinmagani aytiladi
                    }
                }
                Toast.makeText(
                    this,
                    if (ok) "Zaxira nusxa saqlandi" else "Zaxira olinmadi. Qaytadan urinib köring.",
                    Toast.LENGTH_LONG,
                ).show()
            }
            REQ_FOREIGN -> {
                if (resultCode != RESULT_OK || uri == null) return
                val bytes = readLimited(uri, 20 shl 20)
                if (bytes == null) toastLong("Fayl öqilmadi yoki juda katta") else readForeign(bytes)
            }
            REQ_IMPORT -> {
                if (resultCode != RESULT_OK || uri == null) return
                val bytes = try {
                    contentResolver.openInputStream(uri)?.use { it.readBytes() }
                } catch (t: Throwable) {
                    null
                }
                if (bytes == null || bytes.size > 5 shl 20) {
                    Toast.makeText(this, "Fayl öqilmadi", Toast.LENGTH_SHORT).show()
                    return
                }
                askPassphrase(confirm = false) { pass ->
                    Thread {
                        val items = try {
                            Vault.readBackup(bytes, pass)
                        } catch (t: Throwable) {
                            null
                        } finally {
                            pass.fill(' ')
                        }
                        runOnUiThread {
                            when {
                                items == null -> toastLong("Bosh parol notöğri yoki fayl buzuq")
                                items.isEmpty() -> toastLong("Bu zaxirada parol yöq")
                                else -> restore(items)
                            }
                        }
                    }.start()
                }
            }
        }
    }

    private fun buildVoiceCard() {
        val c = card("Ovozli kiritiş")
        voiceStatus = label("", 14f, ink)
        c.addView(voiceStatus)
        c.addView(pill("Model faylini tanlaş") {
            val i = Intent(Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType("*/*")
                .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            startActivityForResult(i, REQ_VOICE)
        }, lp().apply { topMargin = dpi(8) })
        voiceDelete = pill("Modelni öçiriş") {
            VoiceModel.delete(filesDir)
            refreshVoiceCard()
        }
        c.addView(voiceDelete, lp().apply { topMargin = dpi(8) })
        voiceRestore = pill("Ilovadagi modelni tiklaş") {
            VoiceModel.allowRestore(filesDir)
            prepareBundledVoice()
        }
        c.addView(voiceRestore, lp().apply { topMargin = dpi(8) })
        c.addView(
            label(
                "«Soz-ovozli» ilovasida model özi örnatiladi. Oddiy ilovada soz-ovoz-model.zip faylini " +
                    "bir marta tanlang (taxminan 170 MB, telefonda 235 MB joy oladi). " +
                    "Keyin qatorda mikrofon tugmasi çiqadi: bosib gapiring, yana bosing — matn yoziladi. " +
                    "Ovoz telefonning özida matnga aylantiriladi, heç qayerga yuborilmaydi va saqlanmaydi. " +
                    "Model faqat işlatilayotganda xotiraga yuklanadi.",
                12f, muted,
            ),
            lp().apply { topMargin = dpi(8) },
        )
        refreshVoiceCard()
        prepareBundledVoice()
    }

    private fun prepareBundledVoice() {
        if (!hasBundledVoice(this) || VoiceModel.isRemoved(filesDir) || VoiceModel.isInstalled(filesDir)) {
            refreshVoiceCard()
            return
        }
        voiceStatus.text = "Model tayyorlanyapti…"
        voiceRestore.visibility = View.GONE
        unpackBundledVoice(this) { refreshVoiceCard() }
    }

    private fun refreshVoiceCard() {
        val ok = VoiceModel.isInstalled(filesDir)
        voiceStatus.text = if (ok) "✓ Model örnatilgan" else "Model örnatilmagan"
        voiceDelete.visibility = if (ok) View.VISIBLE else View.GONE
        voiceRestore.visibility = if (!ok && hasBundledVoice(this)) View.VISIBLE else View.GONE
    }

    private fun importVoiceModel(data: Intent) {
        val clip = data.clipData
        val uris = if (clip != null) List(clip.itemCount) { clip.getItemAt(it).uri } else listOfNotNull(data.data)
        voiceStatus.text = "Model köçirilyapti…"
        val resolver = contentResolver
        val dir = filesDir
        Thread {
            val result = runCatching {
                val sources = uris.map { uri ->
                    val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { q ->
                        if (q.moveToFirst()) q.getString(0) else null
                    } ?: uri.lastPathSegment.orEmpty()
                    name to { checkNotNull(resolver.openInputStream(uri)) { "fayl oçilmadi" } }
                }
                VoiceModel.import(dir, sources)
            }
            runOnUiThread {
                refreshVoiceCard()
                result.onFailure { voiceStatus.text = "Köçirib bölmadi: ${it.message}" }
                result.onSuccess { missing ->
                    if (missing.isNotEmpty()) {
                        voiceStatus.text = "Bu fayl mos emas. Yetişmaydi: ${missing.joinToString()}"
                    } else if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                        requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), REQ_MIC)
                    }
                }
            }
        }.start()
    }

    private fun buildSourcesCard() {
        val c = card("Manbalar")
        c.addView(
            label(
                "Söz tahmini modellari oçiq matnlardan yasalgan:\n" +
                    "• Özbek tili korpusi — Raqamli texnologiyalar vazirligi, Digitaluz/uzbek-language-corpus " +
                    "(ODC-By 1.0): 5,6 mln hujjat, ~6 mlrd söz (faqat söz statistikasi)\n" +
                    "• UzCrawl — tahrirchi (Apache-2.0): özbekça Telegram bloglari\n" +
                    "• UzBooks — tahrirchi (Apache-2.0): özbekça badiiy kitoblar (faqat söz statistikasi)\n" +
                    "• Tatoeba — tatoeba.org (CC BY 2.0 FR): inglizça va ruscha gaplar\n" +
                    "Ovozli kiritiş: Ovoz STT v1 220M — OvozAI (Apache-2.0), asos model GigaAM Multilingual " +
                    "(MIT, © 2024 GigaChat Team); ONNX Runtime — Microsoft (MIT).\n" +
                    "Emoji paneli: AndroidX Emoji2 (Apache-2.0).",
                13f, ink,
            ),
        )
    }

    // ---------------------------------------------------------------- holat

    private fun refreshSetupStatus() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        val enabled = imm.enabledInputMethodList.any { it.packageName == packageName }
        val cur = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD) ?: ""
        val selected = cur.startsWith("$packageName/")
        step1Status.text = if (enabled) "✓ Yoqilgan" else "Hali yoqilmagan"
        step2Status.text = if (selected) "✓ Tanlangan" else "Hali tanlanmagan"
    }

    private fun refreshPreview() {
        val theme = prefs.theme()
        preview.theme = theme
        preview.keyHeightPx = dp(prefs.keyHeightDp.toFloat())
        preview.textScale = prefs.textScalePct / 100f
        preview.cornerPx = dp(prefs.cornerDp.toFloat())
        preview.showHints = prefs.showHints
        preview.hapticOn = prefs.haptic
        preview.soundOn = prefs.sound
        preview.langName = previewLang.label
        preview.langShorts = Lang.entries.map { it.short }
        preview.setLayout(Layouts.letters(previewLang, prefs.numberRow, prefs.uzLayout, prefs.separateLetters))
        layoutButtons.forEachIndexed { i, b -> styleChip(b, i == prefs.uzLayout) }
        previewBox.background = GradientDrawable().apply {
            setColor(theme.background)
            cornerRadius = dp(14f)
        }
        val night = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        for ((mode, swatch) in themeTiles) {
            swatch.theme = if (mode == 3) {
                Themes.custom(prefs.colorBg, prefs.colorKey, prefs.colorText, prefs.colorAccent)
            } else {
                Themes.preset(mode, night) ?: Themes.light
            }
            swatch.selectedTile = mode == prefs.themeMode
        }
        langButtons.forEachIndexed { i, b -> styleChip(b, Lang.entries[i] == previewLang) }
    }

    // ---------------------------------------------------------------- kichik yordamchilar

    private fun dpi(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun dp(v: Float): Float = v * resources.displayMetrics.density

    private fun lp(): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

    private fun rounded(color: Int, radiusDp: Float) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radiusDp)
    }

    private fun label(s: String, sp: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s
        textSize = sp
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun card(title: String): LinearLayout {
        val c = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpi(16), dpi(14), dpi(16), dpi(16))
            background = rounded(cardBg, 16f)
        }
        c.addView(label(title.uppercase(), 12f, muted, bold = true), lp().apply { bottomMargin = dpi(8) })
        content.addView(c, lp().apply { topMargin = dpi(14) })
        return c
    }

    private fun pill(text: String, onClick: () -> Unit): TextView = TextView(this).apply {
        this.text = text
        textSize = 15f
        setTextColor(0xFFFFFFFF.toInt())
        gravity = Gravity.CENTER
        setPadding(dpi(16), dpi(11), dpi(16), dpi(11))
        background = rounded(accent, 12f)
        setOnClickListener { onClick() }
    }

    private fun chip(text: String, onClick: () -> Unit): TextView = TextView(this).apply {
        this.text = text
        textSize = 14f
        gravity = Gravity.CENTER
        setPadding(dpi(8), dpi(9), dpi(8), dpi(9))
        setOnClickListener { onClick() }
        styleChip(this, false)
    }

    private fun styleChip(b: TextView, selected: Boolean) {
        b.background = rounded(if (selected) accent else pageBg, 10f)
        b.setTextColor(if (selected) 0xFFFFFFFF.toInt() else ink)
    }

    private fun switchRow(parent: LinearLayout, text: String, value: Boolean, onChange: (Boolean) -> Unit) {
        val s = Switch(this).apply {
            this.text = text
            textSize = 15f
            setTextColor(ink)
            isChecked = value
            setPadding(0, dpi(6), 0, dpi(6))
            setOnCheckedChangeListener { _, v ->
                onChange(v)
                refreshPreview()
            }
        }
        parent.addView(s, lp())
    }

    private fun slider(
        parent: LinearLayout,
        name: String,
        min: Int,
        max: Int,
        value: Int,
        unit: String,
        onChange: (Int) -> Unit,
    ) {
        val title = label("$name: $value$unit", 14f, ink)
        parent.addView(title, lp().apply { topMargin = dpi(6) })
        val bar = SeekBar(this).apply {
            this.max = max - min
            progress = value - min
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val v = progress + min
                    title.text = "$name: $v$unit"
                    if (fromUser) {
                        onChange(v)
                        refreshPreview()
                    }
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        parent.addView(bar, lp())
    }

    private fun colorRow(parent: LinearLayout, name: String, get: () -> Int, set: (Int) -> Unit) {
        val hsv = FloatArray(3)
        Color.colorToHSV(get(), hsv)

        val swatch = View(this).apply { background = rounded(get(), 14f) }
        val head = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dpi(8), 0, dpi(8))
        }
        head.addView(swatch, LinearLayout.LayoutParams(dpi(28), dpi(28)))
        head.addView(label(name, 15f, ink), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = dpi(12)
        })

        val bars = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }

        fun apply() {
            val c = Color.HSVToColor(hsv)
            set(c)
            swatch.background = rounded(c, 14f)
            refreshPreview()
        }

        fun addBar(max: Int, start: Int, onValue: (Int) -> Unit) {
            val sb = SeekBar(this).apply {
                this.max = max
                progress = start
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                        if (fromUser) {
                            onValue(progress)
                            apply()
                        }
                    }

                    override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                    override fun onStopTrackingTouch(seekBar: SeekBar?) {}
                })
            }
            bars.addView(sb, lp())
        }
        addBar(360, hsv[0].toInt()) { hsv[0] = it.toFloat() }
        addBar(100, (hsv[1] * 100).toInt()) { hsv[1] = it / 100f }
        addBar(100, (hsv[2] * 100).toInt()) { hsv[2] = it / 100f }

        head.setOnClickListener {
            bars.visibility = if (bars.visibility == View.GONE) View.VISIBLE else View.GONE
        }
        parent.addView(head, lp())
        parent.addView(bars, lp())
    }

    private companion object {
        /** Şifrlangan zaxira: fayl oynasi oçiq payt ekran burilsa, oyna qayta quriladi, bu esa qoladi. */
        private var pendingExport: ByteArray? = null

        const val REQ_EXPORT = 61
        const val REQ_IMPORT = 62
        const val REQ_VOICE = 63
        const val REQ_MIC = 64
        const val REQ_FOREIGN = 65
    }
}
