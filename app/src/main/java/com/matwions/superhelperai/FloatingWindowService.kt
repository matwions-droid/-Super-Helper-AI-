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
import android.view.View
import android.view.WindowManager
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeBackend
import com.google.firebase.ai.ai
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.abs

class FloatingWindowService : Service() {
    private lateinit var windowManager: WindowManager
    private var bubble: TextView? = null
    private var panel: LinearLayout? = null
    private lateinit var params: WindowManager.LayoutParams
    private var expanded = false
    private var downX = 0f
    private var downY = 0f
    private var startX = 0
    private var startY = 0
    private var dragged = false

    private val purple = Color.rgb(124, 78, 255)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val geminiModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI())
            .generativeModel("gemini-4-hydrogen")
    }

    override fun onCreate() {
        super.onCreate()
        Firebase.initialize(context = this)
        Firebase.appCheck.installAppCheckProviderFactory(
            DebugAppCheckProviderFactory.getInstance()
        )
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        showBubble()
    }

    private fun baseParams(width: Int, height: Int): WindowManager.LayoutParams =
        WindowManager.LayoutParams(
            width, height,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 180
        }

    private fun rounded(color: Int, radius: Float, stroke: Int = 0): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius
            if (stroke > 0) setStroke(stroke, Color.WHITE)
        }

    private fun showBubble() {
        expanded = false
        panel?.let { runCatching { windowManager.removeView(it) } }
        panel = null
        val size = (64 * resources.displayMetrics.density).toInt() // approximately 1 cm
        val view = TextView(this).apply {
            text = "✦"
            textSize = 23f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = rounded(purple, 14f * resources.displayMetrics.density)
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
        expanded = true
        val density = resources.displayMetrics.density
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((14*density).toInt(), (12*density).toInt(), (14*density).toInt(), (12*density).toInt())
            background = rounded(Color.rgb(25, 22, 42), 22f*density, (1*density).toInt())
            elevation = 18f
        }
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val title = TextView(this).apply {
            text = "✦  Super Helper AI"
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
        header.addView(title, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(close)
        val answer = TextView(this).apply {
            text = "Привіт! Я тут. Напиши запитання — поле чату готове до підключення AI."
            textSize = 14f
            setTextColor(Color.WHITE)
            setPadding(0, (18*density).toInt(), 0, (18*density).toInt())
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
                if (message.isNotEmpty()) {
                    input.setText("")
                    answer.text = "Gemini думає..."
                    isEnabled = false
                    serviceScope.launch {
                        try {
                            val response = geminiModel.generateContent(message)
                            answer.text = response.text ?: "Gemini не повернув текстову відповідь."
                        } catch (error: Exception) {
                            answer.text = "Не вдалося зв'язатися з Gemini. Перевір Firebase, google-services.json та App Check. Деталі: ${error.localizedMessage ?: "невідома помилка"}"
                        } finally {
                            isEnabled = true
                        }
                    }
                }
            }
        }
        root.addView(header)
        root.addView(answer)
        root.addView(input, LinearLayout.LayoutParams(-1, (48*density).toInt()))
        root.addView(send, LinearLayout.LayoutParams(-1, -2).apply { topMargin = (8*density).toInt() })
        val w = (290*density).toInt()
        val h = (250*density).toInt()
        val p = baseParams(w, h).apply {
            flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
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
}
