package com.example.helloworld
import android.net.Uri
import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.content.Intent
import android.provider.Settings
import android.media.projection.MediaProjectionManager
import android.content.Context
import android.os.Build
import android.graphics.Color
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {

    private val captureRequest = 1001
    private lateinit var status: TextView
    private lateinit var detection: TextView

    private val handler = Handler(Looper.getMainLooper())

    private val updateDisplay = object : Runnable {
        override fun run() {
            detection.text = GameVision.lastReport
            handler.postDelayed(this, 500)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(25, 30, 25, 30)
            setBackgroundColor(Color.rgb(18, 20, 30))
        }

        val title = TextView(this).apply {
            text = "SUBWAY AUTO BOT"
            textSize = 27f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        status = TextView(this).apply {
            text = "BOT: READY"
            textSize = 18f
            setTextColor(Color.GREEN)
            gravity = Gravity.CENTER
        }

        detection = TextView(this).apply {
            text = "Waiting for screen capture"
            textSize = 16f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        fun addButton(label: String, action: () -> Unit) {
            val button = Button(this).apply {
                text = label
                setOnClickListener { action() }
            }
            layout.addView(button)
        }

        layout.addView(title)
        layout.addView(status)
        layout.addView(detection)

        addButton("ENABLE ACCESSIBILITY") {
            startActivity(
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            )
        }
addButton("ENABLE FLOATING PANEL") {
    if (Build.VERSION.SDK_INT >= 23 &&
        !android.provider.Settings.canDrawOverlays(this)
    ) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        startActivity(intent)
    } else {
        startService(
            Intent(this, FloatingControlService::class.java)
        )
        status.text = "FLOATING PANEL ACTIVE"
    }
}
        addButton("START SCREEN CAPTURE") {
            val manager = getSystemService(
                Context.MEDIA_PROJECTION_SERVICE
            ) as MediaProjectionManager

            startActivityForResult(
                manager.createScreenCaptureIntent(),
                captureRequest
            )
        }

        addButton("STOP SCREEN CAPTURE") {
            stopService(
                Intent(this, ScreenCaptureService::class.java)
            )
            status.text = "CAPTURE STOPPED"
            status.setTextColor(Color.LTGRAY)
        }

        addButton("TEST SWIPE LEFT") {
            testGesture { it.swipeLeft() }
        }

        addButton("TEST SWIPE RIGHT") {
            testGesture { it.swipeRight() }
        }

        addButton("TEST JUMP") {
            testGesture { it.jump() }
        }

        addButton("TEST SLIDE") {
            testGesture { it.slide() }
        }

        setContentView(layout)
    }

    private fun testGesture(action: (BotAccessibilityService) -> Unit) {
        val service = BotAccessibilityService.instance

        if (service == null) {
            status.text = "ENABLE ACCESSIBILITY FIRST"
            status.setTextColor(Color.RED)
        } else {
            action(service)
            status.text = "GESTURE SENT"
            status.setTextColor(Color.GREEN)
        }
    }

    @Deprecated("Uses screen capture permission result")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == captureRequest &&
            resultCode == RESULT_OK &&
            data != null
        ) {
            val serviceIntent = Intent(
                this,
                ScreenCaptureService::class.java
            ).apply {
                putExtra("resultCode", resultCode)
                putExtra("data", data)
            }

            if (Build.VERSION.SDK_INT >= 26) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }

            status.text = "SCREEN CAPTURE ACTIVE"
        }
    }

    override fun onResume() {
        super.onResume()
        handler.post(updateDisplay)
    }

    override fun onPause() {
        handler.removeCallbacks(updateDisplay)
        super.onPause()
    }
}
