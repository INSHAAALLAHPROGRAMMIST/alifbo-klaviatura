package uz.alifbo.klaviatura

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast

/** Ko'rinmas oraliq oyna: klaviatura xizmati özi ruxsat söray olmaydi. */
class MicPermissionActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQ)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        val ok = grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED
        val text = if (ok) {
            "Ruxsat berildi. Mikrofon tugmasini yana bosing"
        } else {
            "Mikrofon ruxsatisiz ovozli kiritiş işlamaydi (Android sozlamalaridan berish mumkin)"
        }
        Toast.makeText(this, text, Toast.LENGTH_LONG).show()
        finish()
    }

    private companion object {
        const val REQ = 71
    }
}
