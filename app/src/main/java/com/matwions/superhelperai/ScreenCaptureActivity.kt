package com.matwions.superhelperai

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast

class ScreenCaptureActivity : Activity() {
    private val requestCode = 7412
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        startActivityForResult(manager.createScreenCaptureIntent(), requestCode)
    }
    @Deprecated("Deprecated by Android; retained for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != this.requestCode || resultCode != RESULT_OK || data == null) {
            Toast.makeText(this, "Дозвіл на читання екрана не надано.", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        val capture = Intent(this, ScreenCaptureService::class.java).apply {
            putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, resultCode)
            putExtra(ScreenCaptureService.EXTRA_RESULT_DATA, data)
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(capture) else startService(capture)
        } catch (error: Exception) {
            Toast.makeText(this, "Не вдалося запустити читання екрана: ${error.localizedMessage}", Toast.LENGTH_LONG).show()
        }
        finish()
    }
}
