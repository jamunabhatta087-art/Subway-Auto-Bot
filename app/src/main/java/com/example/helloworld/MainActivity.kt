
package com.example.helloworld

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {

    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(30, 30, 30, 30)
            setBackgroundColor(Color.rgb(18, 20, 30))
        }

        val title = TextView(this).apply {
            text = "SUBWAY AUTO BOT"
            textSize = 27f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        status = TextView(this).apply {
            text = "BOT: STOPPED"
            textSize = 20f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }

        val start = Button(this).apply {
            text = "START AUTO"
        }

        val stop = Button(this).apply {
            text = "STOP BOT"
        }

        val description = TextView(this).apply {
            text = "Automatic Coin Collection\nObstacle Detection\nTrain Avoidance"
            textSize = 16f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        layout.addView(title)
        layout.addView(status)
        layout.addView(start)
        layout.addView(stop)
        layout.addView(description)

        setContentView(layout)

        start.setOnClickListener {
            status.text = "BOT: READY"
            status.setTextColor(Color.GREEN)
        }

        stop.setOnClickListener {
            status.text = "BOT: STOPPED"
            status.setTextColor(Color.LTGRAY)
        }
    }
}

