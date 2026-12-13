package uz.alifbo.sttsinov

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Haqiqiy model bilan emulyatorda: namuna.wav (Gapiring sintez qilgan 12 s nutq, CC BY 4.0,
 * https://gapi.uz) matnga aylanişi kerak.
 */
@RunWith(AndroidJUnit4::class)
class SttTest {
    @Test
    fun namunaMatngaAylanadi() {
        val inst = InstrumentationRegistry.getInstrumentation()
        val wav = inst.context.assets.open("namuna.wav").readBytes()
        // ffmpeg WAV sarlavhasida qöşimça bölak bölişi mumkin: "data" bölagini topamiz
        val boş = String(wav, 0, 200, Charsets.ISO_8859_1).indexOf("data") + 8
        val b = ByteBuffer.wrap(wav, boş, wav.size - boş).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        val x = ShortArray(b.remaining()).also { b.get(it) }

        OvozStt(OvozStt.tayyorla(inst.targetContext), 2).use { stt ->
            val natija = Matn.yangiAlifbo(stt.matn(x))
            println("NATIJA: $natija")
            for (söz in listOf("talabalar", "savoldan", "Kompyuter", "öylab")) {
                assertTrue("«$söz» yöq: $natija", natija.contains(söz, ignoreCase = true))
            }
        }
    }
}
