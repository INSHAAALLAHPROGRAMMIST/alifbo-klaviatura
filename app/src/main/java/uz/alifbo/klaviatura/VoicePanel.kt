package uz.alifbo.klaviatura

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

interface VoiceHandler {
    fun onVoiceDone()
    fun onVoiceCancel()
}

/** Klaviatura o'rnidagi ovozli kiritiş paneli: katta mikrofon tugmasi, holat va «Bekor qiliş». */
@SuppressLint("ViewConstructor")
class VoicePanel(context: Context, private val handler: () -> VoiceHandler?) : LinearLayout(context) {
    private var theme: KbTheme = Themes.light
    private val status = TextView(context)
    private val button = MicButton(context)
    private val cancel = TextView(context)
    private var busy = false
    private var failed = false

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL or Gravity.CENTER_VERTICAL
        status.textSize = 16f
        status.gravity = Gravity.CENTER
        status.setPadding(dp(16f).toInt(), 0, dp(16f).toInt(), 0)
        addView(status, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(button, LayoutParams(dp(112f).toInt(), dp(112f).toInt()))
        cancel.textSize = 15f
        cancel.typeface = Typeface.DEFAULT_BOLD
        cancel.setPadding(dp(24f).toInt(), dp(10f).toInt(), dp(24f).toInt(), dp(10f).toInt())
        cancel.setOnClickListener { handler()?.onVoiceCancel() }
        addView(cancel, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        button.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            if (failed) handler()?.onVoiceCancel() else if (!busy) handler()?.onVoiceDone()
        }
        button.contentDescription = "Gapirişni tugatiş"
    }

    fun applyTheme(t: KbTheme) {
        theme = t
        setBackgroundColor(t.background)
        status.setTextColor(t.text)
        cancel.setTextColor(t.accent)
        button.invalidate()
    }

    fun listening(level: Float, seconds: Int) {
        busy = false
        failed = false
        keepScreenOn = true
        status.text = "Gapiring · %d:%02d — tugatiş uçun mikrofonni bosing".format(seconds / 60, seconds % 60)
        cancel.text = "Bekor qiliş"
        button.level = level
        button.invalidate()
    }

    fun working() {
        busy = true
        keepScreenOn = false
        status.text = "Matnga aylantirilyapti…"
        cancel.text = "Bekor qiliş"
        button.level = 0f
        button.invalidate()
    }

    fun message(text: String) {
        busy = false
        failed = true
        keepScreenOn = false
        status.text = text
        cancel.text = "Yopiş"
        button.level = 0f
        button.invalidate()
    }

    private fun dp(v: Float): Float = v * resources.displayMetrics.density

    private inner class MicButton(context: Context) : View(context) {
        var level = 0f
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onDraw(canvas: Canvas) {
            val cx = width / 2f
            val cy = height / 2f
            val r = dp(36f)
            paint.style = Paint.Style.FILL
            if (level > 0f) {
                paint.color = theme.accent
                paint.alpha = 60
                canvas.drawCircle(cx, cy, r + dp(18f) * level, paint)
            }
            paint.color = if (busy || failed) theme.keySpecial else theme.accent
            paint.alpha = 255
            canvas.drawCircle(cx, cy, r, paint)
            paint.color = if (busy || failed) theme.textSpecial else theme.accentText
            Icons.mic(canvas, paint, cx, cy, dp(34f))
        }
    }
}
