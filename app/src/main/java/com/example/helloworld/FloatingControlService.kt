
package com.example.helloworld

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class FloatingControlService : Service() {

    private lateinit var windowManager: WindowManager
    private var panel: LinearLayout? = null
    private var status: TextView? = null
    private var detection: TextView? = null

    private val handler = Handler(Looper.getMainLooper())

    private val updater = object : Runnable {
        override fun run() {
            status?.text = BotController.lastAction
            detection?.text = GameVision.lastReport.take(1200)
            handler.postDelayed(this, 500L)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()

        windowManager = getSystemService(WINDOW_SERVICE)
            as WindowManager

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14, 14, 14, 14)
            setBackgroundColor(Color.rgb(22, 28, 42))
        }

        val title = TextView(this).apply {
            text = "RAIL RUSH AUTO BOT"
            textSize = 17f
            setTextColor(Color.WHITE)
        }

        status = TextView(this).apply {
            text = "BOT STOPPED"
            textSize = 14f
            setTextColor(Color.GREEN)
        }

        detection = TextView(this).apply {
            text = "Waiting for screen capture"
            textSize = 10f
            setTextColor(Color.WHITE)
        }

        fun addButton(label: String, action: () -> Unit) {
            layout.addView(Button(this).apply {
                text = label
                setOnClickListener { action() }
            })
        }

        layout.addView(title)
        layout.addView(status)
        layout.addView(detection)

        addButton("START BOT") {
            BotController.start()
        }

        addButton("STOP BOT") {
            BotController.stop()
        }

        addButton("STOP SCREEN CAPTURE") {
            BotController.stop()
            stopService(Intent(this, ScreenCaptureService::class.java))
        }

        addButton("CLOSE PANEL") {
            BotController.stop()
            stopSelf()
        }

        val overlayType =
            if (Build.VERSION.SDK_INT >= 26) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )

        params.gravity = Gravity.TOP or Gravity.START
        params.x = 15
        params.y = 120

        try {
            windowManager.addView(layout, params)
            panel = layout
        } catch (e: Exception) {
            stopSelf()
            return
        }

        handler.post(updater)
    }

    override fun onDestroy() {
        handler.removeCallbacks(updater)
        BotController.stop()

        panel?.let {
            if (it.isAttachedToWindow) {
                windowManager.removeView(it)
            }
        }

        panel = null
        super.onDestroy()
    }
}
