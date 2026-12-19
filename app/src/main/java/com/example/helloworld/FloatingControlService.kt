package com.example.helloworld

import android.app.*
import android.content.*
import android.graphics.PixelFormat
import android.os.*
import android.view.*
import android.widget.*
import android.graphics.Color

class FloatingControlService : Service() {

    private lateinit var windowManager: WindowManager
    private var panel: LinearLayout? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(15, 12, 15, 12)
            setBackgroundColor(Color.rgb(25, 30, 45))
        }

        val title = TextView(this).apply {
            text = "SUBWAY BOT"
            textSize = 16f
            setTextColor(Color.WHITE)
        }

        val start = Button(this).apply {
            text = "START"
            setOnClickListener {
                Toast.makeText(
                    this@FloatingControlService,
                    "Bot controls ready - automation not enabled",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        val stop = Button(this).apply {
            text = "STOP"
            setOnClickListener {
                stopSelf()
            }
        }

        layout.addView(title)
        layout.addView(start)
        layout.addView(stop)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )

        params.gravity = Gravity.TOP or Gravity.START
        params.x = 30
        params.y = 150

        if (Build.VERSION.SDK_INT >= 26) {
            windowManager.addView(layout, params)
        }

        panel = layout
    }

    override fun onDestroy() {
        panel?.let {
            windowManager.removeView(it)
        }
        panel = null
        super.onDestroy()
    }
}
