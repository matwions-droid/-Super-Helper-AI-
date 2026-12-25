package com.matwions.superhelperai

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var keyInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val density = resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(24), dp(24), dp(24))
            setBackgroundColor(Color.rgb(15, 13, 28))
        }
        val title = TextView(this).apply {
            text = "Super Helper AI"
            textSize = 28f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        val info = TextView(this).apply {
            text = "Підключи Gemini один раз, а потім відкривай помічника плаваючою кнопкою."
            textSize = 15f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, dp(14), 0, dp(18))
        }
        val keyLabel = TextView(this).apply {
            text = "Ключ Gemini API"
            textSize = 14f
            setTextColor(Color.WHITE)
        }
        keyInput = EditText(this).apply {
            hint = "Встав API-ключ сюди"
            textSize = 14f
            setSingleLine(true)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            setPadding(dp(12), 0, dp(12), 0)
            setBackgroundColor(Color.rgb(48, 43, 68))
            val saved = ApiKeyStore.read(this@MainActivity)
            if (saved.isNotBlank()) setText(saved)
        }
        val save = Button(this).apply {
            text = "Зберегти ключ"
            setOnClickListener {
                val value = keyInput.text.toString().trim()
                if (value.isBlank()) {
                    Toast.makeText(this@MainActivity, "Спочатку встав ключ Gemini API.", Toast.LENGTH_SHORT).show()
                } else {
                    runCatching { ApiKeyStore.save(this@MainActivity, value) }
                        .onSuccess { Toast.makeText(this@MainActivity, "Ключ збережено на цьому пристрої.", Toast.LENGTH_SHORT).show() }
                        .onFailure { Toast.makeText(this@MainActivity, "Не вдалося зберегти ключ: ${it.localizedMessage}", Toast.LENGTH_LONG).show() }
                }
            }
        }
        val enable = Button(this).apply {
            text = "Увімкнути плаваюче віконце"
            setOnClickListener {
                if (ApiKeyStore.read(this@MainActivity).isBlank()) {
                    Toast.makeText(this@MainActivity, "Спочатку додай ключ Gemini API.", Toast.LENGTH_LONG).show()
                } else if (Settings.canDrawOverlays(this@MainActivity)) {
                    startService(Intent(this@MainActivity, FloatingWindowService::class.java))
                    finish()
                } else {
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                }
            }
        }
        val note = TextView(this).apply {
            text = "Безпека: ключ шифрується на пристрої, але запит до Gemini надсилається напряму з телефона. Не поширюй APK із власним ключем і не надсилай ключ іншим людям. Використовуй API-акаунт, налаштований дорослим."
            textSize = 12f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(16), 0, 0)
        }
        root.addView(title)
        root.addView(info)
        root.addView(keyLabel)
        root.addView(keyInput, LinearLayout.LayoutParams(-1, dp(50)))
        root.addView(save)
        root.addView(enable)
        root.addView(note)
        val brand = TextView(this).apply {
            text = "By Pix Studio"
            textSize = 12f
            setTextColor(Color.rgb(190, 150, 255))
            gravity = Gravity.CENTER
            setPadding(0, dp(18), 0, 0)
        }
        root.addView(brand)
        setContentView(root)
    }
}
