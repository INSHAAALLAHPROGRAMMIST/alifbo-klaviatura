package uz.alifbo.klaviatura

import android.content.Context
import android.os.Handler
import android.os.Looper

/** Bu APK içida ovoz modeli bormi (Soz-ovozli). */
fun hasBundledVoice(context: Context): Boolean =
    context.assets.list("")?.contains(VoiceModel.ZIP) == true

/** Modelli APK'dagi zip'ni fonda yoyadi. [onDone] asosiy oqimda çaqiriladi. */
fun unpackBundledVoice(context: Context, onDone: () -> Unit) {
    val app = context.applicationContext
    Thread {
        // joy yetmasa yoki telefon hali qulfdan çiqmagan bölsa, keyingi işga tuşişda qayta uriniladi
        runCatching {
            if (hasBundledVoice(app)) {
                VoiceModel.unpackBundled(app.filesDir, { app.assets.open(VoiceModel.ZIP) })
            }
        }
        Handler(Looper.getMainLooper()).post(onDone)
    }.apply { isDaemon = true }.start()
}
