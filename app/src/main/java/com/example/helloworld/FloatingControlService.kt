package com.example.helloworld

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class FloatingControlService : Service() {

    private lateinit var windowManager: WindowManager
    private var panel: LinearLayout? = null
    private var status: TextView? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()

        windowManager =
            getSystemService(WINDOW_SERVICE) as WindowManager

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 12, 12, 12)
            setBackgroundColor(Color.rgb(25, 30, 45))
        }

        val title = TextView(this).apply {
            text = "SUBWAY BOT"
            textSize = 17f
            setTextColor(Color.WHITE)
        }

        status = TextView(this).apply {
            text = "DETECTION ONLY"
            setTextColor(Color.GREEN)
            textSize = 13f
        }

        val start = Button(this).apply {
            text = "START SCANNING"
            setOnClickListener {
                status?.text = "SCREEN ANALYSIS ACTIVE"
                Toast.makeText(
                    this@FloatingControlService,
                    "Screen analysis status updated",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        val stop = Button(this).apply {
            text = "STOP CAPTURE"
            setOnClickListener {
                stopService(
                    Intent(
                        this@FloatingControlService,
                        ScreenCaptureService::class.java
                    )
                )
                status?.text = "CAPTURE STOPPED"
            }
        }

        val close = Button(this).apply {
            text = "CLOSE PANEL"
            setOnClickListener {
                stopSelf()
            }
        }

        layout.addView(title)
        layout.addView(status)
        layout.addView(start)
        layout.addView(stop)
        layout.addView(close)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )

        params.gravity = Gravity.TOP or Gravity.START
        params.x = 20
        params.y = 150

        windowManager.addView(layout, params)
        panel = layout
    }

    override fun onDestroy() {
        panel?.let {
            if (it.isAttachedToWindow) {
                windowManager.removeView(it)
            }
        }
        panel = null
        super.onDestroy()
    }
}
