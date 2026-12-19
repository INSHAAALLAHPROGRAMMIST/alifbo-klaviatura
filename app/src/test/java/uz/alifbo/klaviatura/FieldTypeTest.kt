package uz.alifbo.klaviatura

import android.text.InputType
import android.view.inputmethod.EditorInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** PIN (raqamli parol) maydoni ham parol sanaladi: bufer taklif qilinmaydi, parollar ombori işlaydi. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FieldTypeTest {

    @Test
    fun parolVaPinMaydonlariTaniladi() {
        val text = InputType.TYPE_CLASS_TEXT
        val number = InputType.TYPE_CLASS_NUMBER
        assertTrue(FieldKind.isPasswordType(text or InputType.TYPE_TEXT_VARIATION_PASSWORD))
        assertTrue(FieldKind.isPasswordType(text or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD))
        assertTrue(FieldKind.isPasswordType(text or InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD))
        assertTrue(FieldKind.isPasswordType(number or InputType.TYPE_NUMBER_VARIATION_PASSWORD))
        // bayroqlar (masalan, ishorali raqam) natijani özgartirmaydi
        assertTrue(FieldKind.isPasswordType(number or InputType.TYPE_NUMBER_VARIATION_PASSWORD or InputType.TYPE_NUMBER_FLAG_SIGNED))
    }

    @Test
    fun oddiyMaydonlarParolEmas() {
        assertFalse(FieldKind.isPasswordType(InputType.TYPE_CLASS_NUMBER))
        assertFalse(FieldKind.isPasswordType(InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL))
        assertFalse(FieldKind.isPasswordType(InputType.TYPE_CLASS_PHONE))
        assertFalse(FieldKind.isPasswordType(InputType.TYPE_CLASS_TEXT))
        assertFalse(FieldKind.isPasswordType(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS))
        assertFalse(FieldKind.isPasswordType(0))
    }

    @Test
    fun pinMaydoniParolTuriBilanMosKeladi() {
        val info = EditorInfo().apply { inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD }
        assertEquals(FieldKind.PASSWORD, FieldKind.of(info))
        assertTrue(FieldKind.of(info).isPassword)
    }
}
