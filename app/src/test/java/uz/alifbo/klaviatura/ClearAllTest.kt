package uz.alifbo.klaviatura

import android.content.Context
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View.MeasureSpec
import androidx.test.core.app.ApplicationProvider
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

/** Öçiriş tugmasi bosib turilsa ⓧ çiqadi; unga surib qöyib yuborilsa — hammasi öçadi. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ClearAllTest {

    private class Counter : KeyboardListener {
        var deletes = 0
        var clears = 0
        override fun onText(text: String) {}
        override fun onSpace() {}
        override fun onDelete() { deletes++ }
        override fun onEnter() {}
        override fun onShiftTap() {}
        override fun onShiftHold() {}
        override fun onPage(page: Page) {}
        override fun onLanguageNext() {}
        override fun onLanguagePick(index: Int) {}
        override fun onEmoji() {}
        override fun onLanguageSwipe(step: Int) {}
        override fun onClearAll() { clears++ }
        var settings = 0
        var emoji = 0
        override fun onSettings() { settings++ }
    }

    private class Setup(val root: KeyboardRoot, val counter: Counter, val d: Float) {
        // harf sahifasining 3-qatori oxiridagi öçiriş tugmasi (tugma balandligi 52, tepa 6 dp)
        val deleteX get() = root.keyboard.width - 24 * d
        val deleteY get() = (6 + 2 * 52 + 26) * d
    }

    private fun setup(): Setup {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val counter = Counter()
        val root = KeyboardRoot(ctx, counter)
        root.measure(MeasureSpec.makeMeasureSpec(1080, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(2400, MeasureSpec.AT_MOST))
        root.layout(0, 0, 1080, root.measuredHeight)
        return Setup(root, counter, ctx.resources.displayMetrics.density)
    }

    private fun touch(s: Setup, action: Int, x: Float, y: Float) {
        val now = SystemClock.uptimeMillis()
        s.root.keyboard.dispatchTouchEvent(MotionEvent.obtain(now, now, action, x, y, 0))
    }

    private fun pause(ms: Long) = ShadowLooper.idleMainLooper(ms, TimeUnit.MILLISECONDS)

    @Test
    fun bosibTurilsaChiqadiVaSurilibQoyilsaHammasiOchadi() {
        val s = setup()
        touch(s, MotionEvent.ACTION_DOWN, s.deleteX, s.deleteY)
        // darrov bitta belgi öçadi, tugma hali çiqmaydi
        assertEquals(1, s.counter.deletes)
        assertFalse(s.root.overlay.clearShown())
        pause(450)
        assertTrue("uzoq bosişda ⓧ çiqişi kerak", s.root.overlay.clearShown())
        val b = s.root.keyboard.clearBounds!!
        // ⓧ öçiriş tugmasining tepasida
        assertTrue(b.bottom < s.deleteY)
        touch(s, MotionEvent.ACTION_MOVE, b.centerX(), b.centerY())
        val deletesAtButton = s.counter.deletes
        pause(300)
        // ⓧ ustida takroriy öçiriş to'xtaydi
        assertEquals(deletesAtButton, s.counter.deletes)
        touch(s, MotionEvent.ACTION_UP, b.centerX(), b.centerY())
        assertEquals(1, s.counter.clears)
        assertFalse(s.root.overlay.clearShown())
    }

    @Test
    fun globusOynasiningOxirgiBandi_sozlamalar() {
        val s = setup()
        s.root.keyboard.langShorts = listOf("UZ", "EN", "RU", "ЎЗ")
        // pastki qator (4-qator), globus — ikkinçi tugma
        val x = s.root.keyboard.width * 0.17f
        val y = (6 + 3 * 52 + 26) * s.d
        touch(s, MotionEvent.ACTION_DOWN, x, y)
        pause(500)
        // oyna ekran içida: barmoq eng o'ng çetga surilsa oxirgi band (⚙) tanlanadi
        touch(s, MotionEvent.ACTION_MOVE, s.root.keyboard.width - 2f, y)
        touch(s, MotionEvent.ACTION_UP, s.root.keyboard.width - 2f, y)
        assertEquals(1, s.counter.settings)
    }

    @Test
    fun oddiyBosishdaTugmaChiqmaydi() {
        val s = setup()
        touch(s, MotionEvent.ACTION_DOWN, s.deleteX, s.deleteY)
        touch(s, MotionEvent.ACTION_UP, s.deleteX, s.deleteY)
        pause(600)
        assertEquals(1, s.counter.deletes)
        assertEquals(0, s.counter.clears)
        assertFalse(s.root.overlay.clearShown())
    }

    @Test
    fun tugmaningOzidaQoyibYuborilsaOchirmaydi() {
        val s = setup()
        touch(s, MotionEvent.ACTION_DOWN, s.deleteX, s.deleteY)
        pause(450)
        assertTrue(s.root.overlay.clearShown())
        touch(s, MotionEvent.ACTION_UP, s.deleteX, s.deleteY)
        assertEquals(0, s.counter.clears)
        assertFalse(s.root.overlay.clearShown())
    }
}
