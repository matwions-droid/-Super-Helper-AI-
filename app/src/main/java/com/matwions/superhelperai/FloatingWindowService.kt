package com.matwions.superhelperai

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

class FloatingWindowService : Service() {
    private lateinit var windowManager: WindowManager
    private var bubble: TextView? = null
    private var panel: LinearLayout? = null
    private lateinit var params: WindowManager.LayoutParams
    private var downX = 0f
    private var downY = 0f
    private var startX = 0
    private var startY = 0
    private var dragged = false
    private var answerView: TextView? = null
    private val purple = Color.rgb(124, 78, 255)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        showBubble()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) { stopSelf(); return START_NOT_STICKY }
        if (intent?.action == ACTION_OCR_TEXT) {
            if (answerView == null) showPanel()
            val recognized = intent.getStringExtra(EXTRA_OCR_TEXT).orEmpty()
            if (recognized.isBlank()) { answerView?.text = "Не вдалося розпізнати текст на екрані."; return START_NOT_STICKY }
            answerView?.text = "Знайшов текст. Аналізую запитання…"
            val key = ApiKeyStore.read(this)
            if (key.isBlank()) { answerView?.text = "Спочатку додай Gemini API key у головному екрані."; return START_NOT_STICKY }
            serviceScope.launch {
                try {
                    val prompt = "Прочитай текст із екрана. Визнач запитання та дай зрозумілу відповідь українською. Якщо запитань декілька — відповідай по черзі. Текст:\\n$recognized"
                    val response = withContext(Dispatchers.IO) { GeminiApi.ask(key, prompt) }
                    answerView?.text = response
                } catch (error: Exception) { answerView?.text = "Помилка аналізу: ${error.localizedMessage ?: "невідома помилка"}" }
            }
        }
        return START_STICKY
    }

    private fun baseParams(width: Int, height: Int) = WindowManager.LayoutParams(
        width, height,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = 24
        y = 180
    }

    private fun rounded(color: Int, radius: Float, stroke: Int = 0) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius
            if (stroke > 0) setStroke(stroke, Color.WHITE)
        }

    private fun showBubble() {
        panel?.let { runCatching { windowManager.removeView(it) } }
        panel = null
        answerView = null
        val density = resources.displayMetrics.density
        val size = (64 * density).toInt()
        val view = TextView(this).apply {
            text = "✦"
            textSize = 23f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = rounded(purple, 14f * density)
            elevation = 12f
            setOnTouchListener { _, event -> handleBubbleTouch(event) }
        }
        bubble = view
        params = baseParams(size, size)
        windowManager.addView(view, params)
    }

    private fun handleBubbleTouch(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.rawX; downY = event.rawY
                startX = params.x; startY = params.y
                dragged = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = (event.rawX - downX).toInt()
                val dy = (event.rawY - downY).toInt()
                if (abs(dx) > 3 || abs(dy) > 3) dragged = true
                params.x = startX + dx
                params.y = startY + dy
                bubble?.let { windowManager.updateViewLayout(it, params) }
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (!dragged) showPanel()
                return true
            }
        }
        return true
    }

    private fun showPanel() {
        bubble?.let { runCatching { windowManager.removeView(it) } }
        bubble = null
        val density = resources.displayMetrics.density
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((14*density).toInt(), (12*density).toInt(), (14*density).toInt(), (12*density).toInt())
            background = rounded(Color.rgb(25, 22, 42), 22f*density, (1*density).toInt())
            elevation = 18f
        }
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val title = TextView(this).apply {
            text = "✦  Super Helper AI  ·  By Pix Studio"
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        }
        val close = TextView(this).apply {
            text = "  —  ×"
            textSize = 20f
            setTextColor(Color.WHITE)
            gravity = Gravity.END
            setOnClickListener { showBubble() }
        }
        val stop = TextView(this).apply {
            text = "Вимкнути"
            textSize = 12f
            setTextColor(Color.WHITE)
            setPadding((8*density).toInt(), (6*density).toInt(), (8*density).toInt(), (6*density).toInt())
            background = rounded(Color.rgb(190, 48, 75), 10f*density)
            setOnClickListener { stopSelf() }
        }
        header.addView(title, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(stop)
        header.addView(close)
        val answer = TextView(this).apply {
            text = "Привіт! Напиши запитання — відповім через Gemini."
            textSize = 14f
            setTextColor(Color.WHITE)
            setPadding(0, (12*density).toInt(), 0, (12*density).toInt())
        }
        answerView = answer
        val scroll = ScrollView(this).apply {
            addView(answer)
        }
        val input = EditText(this).apply {
            hint = "Напиши повідомлення…"
            textSize = 14f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            background = rounded(Color.rgb(48, 43, 68), 14f*density)
            setPadding((10*density).toInt(), 0, (10*density).toInt(), 0)
        }
        val send = TextView(this).apply {
            text = "Надіслати"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = rounded(purple, 12f*density)
            setPadding(12, 12, 12, 12)
            setOnClickListener {
                val message = input.text.toString().trim()
                val key = ApiKeyStore.read(this@FloatingWindowService)
                if (key.isBlank()) {
                    Toast.makeText(this@FloatingWindowService, "Додай ключ Gemini у головному екрані додатка.", Toast.LENGTH_LONG).show()
                    return@setOnClickListener
                }
                if (message.isNotEmpty()) {
                    input.setText("")
                    answer.text = "Gemini думає…"
                    isEnabled = false
                    serviceScope.launch {
                        try {
                            val response = withContext(Dispatchers.IO) { GeminiApi.ask(key, message) }
                            answer.text = response
                        } catch (error: Exception) {
                            answer.text = "Не вдалося отримати відповідь: ${error.localizedMessage ?: "невідома помилка"}"
                        } finally {
                            isEnabled = true
                        }
                    }
                }
            }
        }
        val readScreen = TextView(this).apply {
            text = "Зчитати запитання з екрана"
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = rounded(Color.rgb(70, 55, 115), 12f*density)
            setPadding(10, 12, 10, 12)
            setOnClickListener {
                val capture = Intent(this@FloatingWindowService, ScreenCaptureActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(capture)
            }
        }
        root.addView(header)
        root.addView(readScreen, LinearLayout.LayoutParams(-1, -2).apply { topMargin = (8*density).toInt() })
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(input, LinearLayout.LayoutParams(-1, (48*density).toInt()))
        root.addView(send, LinearLayout.LayoutParams(-1, -2).apply { topMargin = (8*density).toInt() })
        val p = baseParams((300*density).toInt(), (340*density).toInt()).apply {
            flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
            x = params.x.coerceAtLeast(0)
            y = params.y.coerceAtLeast(0)
        }
        panel = root
        params = p
        windowManager.addView(root, p)
    }

    override fun onDestroy() {
        bubble?.let { runCatching { windowManager.removeView(it) } }
        panel?.let { runCatching { windowManager.removeView(it) } }
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_STOP = "com.matwions.superhelperai.STOP"
        const val ACTION_OCR_TEXT = "com.matwions.superhelperai.OCR_TEXT"
        const val EXTRA_OCR_TEXT = "ocr_text"
    }
}
