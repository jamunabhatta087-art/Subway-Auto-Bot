
package com.example.helloworld

import android.os.Handler
import android.os.Looper

object BotController {

    @Volatile
    var running = false

    @Volatile
    var lastAction = "BOT STOPPED"

    private val handler = Handler(Looper.getMainLooper())

    private const val LOOP_INTERVAL = 180L

    private val loop = object : Runnable {

        override fun run() {

            if (!running) return

            val service = BotAccessibilityService.instance

            if (service == null) {
                running = false
                lastAction = "ACCESSIBILITY DISCONNECTED"
                return
            }

            if (GameVision.lastReport == "Waiting for game screen") {
                lastAction = "WAITING FOR SCREEN"
                handler.postDelayed(this, 500L)
                return
            }

            if (GameVision.lastReport.startsWith("Detection error")) {
                lastAction = "VISION ERROR"
                handler.postDelayed(this, 500L)
                return
            }

            val frame = GameVision.latest
            val move = GameDecisionEngine.decide(frame)

            when (move) {

                BotMove.LEFT -> {
                    lastAction = if (service.swipeLeft()) {
                        "MOVING LEFT"
                    } else {
                        "GESTURE BUSY"
                    }
                }

                BotMove.RIGHT -> {
                    lastAction = if (service.swipeRight()) {
                        "MOVING RIGHT"
                    } else {
                        "GESTURE BUSY"
                    }
                }

                BotMove.JUMP -> {
                    lastAction = if (service.jump()) {
                        "JUMPING"
                    } else {
                        "GESTURE BUSY"
                    }
                }

                BotMove.SLIDE -> {
                    lastAction = if (service.slide()) {
                        "SLIDING"
                    } else {
                        "GESTURE BUSY"
                    }
                }

                BotMove.NONE -> {
                    lastAction = "SCANNING"
                }
            }

            if (running) {
                handler.postDelayed(this, LOOP_INTERVAL)
            }
        }
    }

    @Synchronized
    fun start() {

        if (running) return

        if (BotAccessibilityService.instance == null) {
            lastAction = "ENABLE ACCESSIBILITY FIRST"
            return
        }

        GameDecisionEngine.reset()

        running = true
        lastAction = "BOT STARTED"

        handler.removeCallbacks(loop)
        handler.post(loop)
    }

    @Synchronized
    fun stop() {

        running = false
        handler.removeCallbacks(loop)

        GameDecisionEngine.reset()

        lastAction = "BOT STOPPED"
    }
}
