package uz.alifbo.klaviatura

import android.app.Activity
import android.app.PendingIntent
import android.app.assist.AssistStructure
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.service.autofill.AutofillService
import android.service.autofill.Dataset
import android.service.autofill.FillCallback
import android.service.autofill.FillRequest
import android.service.autofill.FillResponse
import android.service.autofill.SaveCallback
import android.service.autofill.SaveInfo
import android.service.autofill.SaveRequest as SystemSaveRequest
import android.view.autofill.AutofillId
import android.view.autofill.AutofillManager
import android.view.autofill.AutofillValue
import android.widget.RemoteViews
import android.widget.Toast

/**
 * Brauzerdagi parollar. Klaviatura sayt manzilini bilmaydi, avtotöldiriş xizmatiga esa Android uni beradi:
 * har sayt paroli alohida saqlanadi va faqat öşa saytda taklif qilinadi. Ilovalardagi parollar bilan
 * klaviaturaning özi işlaydi, şuning uçun bu xizmat ularga aralaşmaydi (ikki marta söralmasin).
 */
class SozAutofillService : AutofillService() {

    override fun onFillRequest(request: FillRequest, cancellationSignal: CancellationSignal, callback: FillCallback) {
        val response = try {
            val structure = request.fillContexts.lastOrNull()?.structure
            val form = structure?.let { SozAutofill.form(this, it) }
            if (form == null) null else SozAutofill.response(this, form, Prefs(this).vaultAutoSave, unlocked = false)
        } catch (t: Throwable) {
            null // taklif bölmasa ham sahifa odatdagidek işlayveradi
        }
        callback.onSuccess(response)
    }

    /** Tizim «Saqlansinmi?» deb söradi va foydalanuvçi rozi böldi. */
    override fun onSaveRequest(request: SystemSaveRequest, callback: SaveCallback) {
        val form = try {
            request.fillContexts.lastOrNull()?.structure?.let { SozAutofill.form(this, it) }
        } catch (t: Throwable) {
            null
        }
        val pass = form?.typedPassword().orEmpty()
        if (form == null || pass.isEmpty() || pass.length > SaveRequest.MAX) {
            fail(callback, "Parol saqlanmadi: sahifadan öqib bölmadi")
            return
        }
        try {
            val user = form.user?.text?.trim().orEmpty().take(100)
            Vault.remember(this, Cred(Vault.newId(), form.key, form.host, user, pass, System.currentTimeMillis()))
            callback.onSuccess()
        } catch (e: VaultCrypto.NoScreenLock) {
            fail(callback, "Parol saqlanmadi: avval telefonda ekran qulfini (PIN) qöying")
        } catch (e: VaultCrypto.KeyLost) {
            fail(callback, "Parol saqlanmadi. Parollar ombori oçilmadi: Söz sozlamalarida zaxiradan tiklang.")
        } catch (t: Throwable) {
            fail(callback, "Parol saqlanmadi")
        }
    }

    /** Yangi Android xato matnini özi körsatmaydi. */
    private fun fail(callback: SaveCallback, s: String) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show()
        callback.onFailure(s)
    }
}

object SozAutofill {
    private const val MAX_ROWS = 5

    /** Sahifadagi kiriş şakli; işonçli brauzer bölmasa yoki sayt noma'lum bölsa null. */
    fun form(ctx: Context, s: AssistStructure): LoginForm<AutofillId>? {
        // sayt manzilini oynadagi ilovaning özi aytadi: begona ilova yolğon aytib parol söraşi mumkin
        if (!WebField.isTrustedBrowser(ctx, s.activityComponent.packageName)) return null
        val nodes = ArrayList<FormNode<AutofillId>>()
        for (i in 0 until s.windowNodeCount) walk(s.getWindowNodeAt(i).rootViewNode, "", "", nodes)
        return LoginForm.find(nodes)
    }

    private fun walk(n: AssistStructure.ViewNode, host: String, scheme: String, out: MutableList<FormNode<AutofillId>>) {
        val own = n.webDomain
        val h = own ?: host
        // Android 8 sxemani aytmaydi: u yerda sayt noma'lum sanaladi va taklif bölmaydi
        val sch = if (own == null) scheme else if (Build.VERSION.SDK_INT >= 28) n.webScheme.orEmpty() else ""
        val id = n.autofillId
        if (id != null && h.isNotEmpty()) {
            val attrs = n.htmlInfo?.attributes.orEmpty().associate { it.first.lowercase() to it.second.orEmpty() }
            val input = n.htmlInfo?.tag?.lowercase() == "input"
            if (input || n.autofillType == android.view.View.AUTOFILL_TYPE_TEXT) {
                val v = n.autofillValue
                out.add(
                    FormNode(
                        id = id,
                        host = h,
                        scheme = sch,
                        htmlType = if (input) attrs["type"]?.lowercase()?.ifEmpty { "text" } ?: "text" else "",
                        autocomplete = attrs["autocomplete"] ?: n.autofillHints?.joinToString(" ").orEmpty(),
                        name = "${attrs["name"].orEmpty()} ${attrs["id"].orEmpty()}",
                        inputType = n.inputType,
                        text = (if (v != null && v.isText) v.textValue else n.text)?.toString().orEmpty(),
                    ),
                )
            }
        }
        for (i in 0 until n.childCount) walk(n.getChildAt(i), h, sch, out)
    }

    private fun row(ctx: Context, title: String, sub: String) =
        RemoteViews(ctx.packageName, R.layout.autofill_item).apply {
            setTextViewText(R.id.autofill_title, title)
            setTextViewText(R.id.autofill_sub, sub)
        }

    /** [unlocked] — hozirgina qulf tasdiqlangan; aks holda qulfli ombor uçun «oçiş» qatori beriladi. */
    fun response(ctx: Context, form: LoginForm<AutofillId>, offerSave: Boolean, unlocked: Boolean): FillResponse? {
        val b = FillResponse.Builder()
        var any = false
        if (form.fill != null) {
            if (Vault.isOpen) {
                for (c in Vault.forApp(form.key).take(MAX_ROWS)) {
                    val view = row(ctx, c.user.ifEmpty { "Saqlangan parol" }, "Söz · ${form.host}")
                    val d = Dataset.Builder(view)
                    form.user?.let { if (c.user.isNotEmpty()) d.setValue(it.id, AutofillValue.forText(c.user)) }
                    d.setValue(form.fill.id, AutofillValue.forText(c.pass))
                    b.addDataset(d.build())
                    any = true
                }
            } else if (!unlocked && Vault.hasEntriesFor(ctx, form.key)) {
                b.setAuthentication(
                    form.fillIds.toTypedArray(),
                    AutofillUnlockActivity.sender(ctx, form),
                    row(ctx, "Söz: parolni oçiş", form.host),
                )
                any = true
            }
        }
        if (offerSave) {
            val s = SaveInfo.Builder(
                SaveInfo.SAVE_DATA_TYPE_USERNAME or SaveInfo.SAVE_DATA_TYPE_PASSWORD,
                form.passwords.map { it.id }.toTypedArray(),
            )
            form.user?.let { s.setOptionalIds(arrayOf(it.id)) }
            // sahifa almaşmay, şakl yöqolib qoladigan saytlar uçun
            s.setFlags(SaveInfo.FLAG_SAVE_ON_ALL_VIEWS_INVISIBLE)
            s.setDescription("Söz ${form.host} parolini telefonda şifrlab saqlaydi")
            b.setSaveInfo(s.build())
            any = true
        }
        return if (any) b.build() else null
    }
}

/** Qulfli ombordan töldiriş: telefon qulfini söraydi va parollarni tizimga qaytaradi. */
class AutofillUnlockActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        if (savedInstanceState != null) {
            finish()
            return
        }
        when (Vault.tryOpen(this)) {
            Vault.Open.OPEN -> done()
            Vault.Open.NEED_AUTH -> VaultBridge.requestUnlock(this) { ok ->
                if (ok && Vault.tryOpen(this) == Vault.Open.OPEN) done() else finish()
            }
            Vault.Open.NO_LOCK -> fail("Avval telefonda ekran qulfini qöying")
            Vault.Open.BROKEN -> fail("Parollar ombori oçilmadi. Söz sozlamalarida zaxiradan tiklang.")
        }
    }

    private fun fail(s: String) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show()
        finish()
    }

    private fun done() {
        // sahifa qulf oçilgunça özgargan bölişi mumkin: şakl tizim bergan yangi holatdan qayta öqiladi
        @Suppress("DEPRECATION")
        val structure = intent.getParcelableExtra<AssistStructure>(AutofillManager.EXTRA_ASSIST_STRUCTURE)
        val form = structure?.let { SozAutofill.form(this, it) }
        if (form != null && form.key == intent.getStringExtra(KEY)) {
            SozAutofill.response(this, form, Prefs(this).vaultAutoSave, unlocked = true)?.let {
                setResult(RESULT_OK, Intent().putExtra(AutofillManager.EXTRA_AUTHENTICATION_RESULT, it))
            }
        }
        finish()
    }

    companion object {
        private const val KEY = "key"

        fun sender(ctx: Context, form: LoginForm<AutofillId>) = PendingIntent.getActivity(
            ctx,
            form.key.hashCode(),
            Intent(ctx, AutofillUnlockActivity::class.java).putExtra(KEY, form.key),
            // tizim intentga sahifa holatini qöşadi, şuning uçun özgaruvçan; nişon aniq körsatilgan
            PendingIntent.FLAG_CANCEL_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0),
        ).intentSender
    }
}
