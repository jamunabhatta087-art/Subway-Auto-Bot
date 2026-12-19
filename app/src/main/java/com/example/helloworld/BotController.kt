package com.example.helloworld

import android.os.Handler
import android.os.Looper

object BotController {

    @Volatile
    var running = false

    @Volatile
    var lastAction = "BOT STOPPED"

    private val handler = Handler(Looper.getMainLooper())

    private val loop = object : Runnable {
        override fun run() {

            if (!running) return

            val frame = GameVision.latest
            val move = GameDecisionEngine.decide(frame)

            when (move) {
                BotMove.LEFT -> {
                    BotAccessibilityService.instance?.swipeLeft()
                    lastAction = "MOVING LEFT"
                }

                BotMove.RIGHT -> {
                    BotAccessibilityService.instance?.swipeRight()
                    lastAction = "MOVING RIGHT"
                }

                BotMove.NONE -> {
                    lastAction = "SCANNING"
                }
            }

            handler.postDelayed(this, 250)
        }
    }

    fun start() {
        if (running) return

        if (BotAccessibilityService.instance == null) {
            lastAction = "ACCESSIBILITY NOT ENABLED"
            return
        }

        running = true
        GameDecisionEngine.reset()
        lastAction = "BOT STARTED"
        handler.post(loop)
    }

    fun stop() {
        running = false
        handler.removeCallbacks(loop)
        lastAction = "BOT STOPPED"
    }
}
