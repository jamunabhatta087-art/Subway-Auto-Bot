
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

            val service = BotAccessibilityService.instance

            if (service == null) {
                stop()
                lastAction = "ACCESSIBILITY DISCONNECTED"
                return
            }

            if (GameVision.lastReport == "Waiting for game screen") {
                lastAction = "WAITING FOR SCREEN"
                handler.postDelayed(this, 500)
                return
            }

            val move = GameDecisionEngine.decide(GameVision.latest)

            when (move) {
                BotMove.LEFT -> {
                    service.swipeLeft()
                    lastAction = "MOVING LEFT"
                }

                BotMove.RIGHT -> {
                    service.swipeRight()
                    lastAction = "MOVING RIGHT"
                }

                BotMove.JUMP -> {
                    service.jump()
                    lastAction = "JUMPING"
                }

                BotMove.SLIDE -> {
                    service.slide()
                    lastAction = "SLIDING"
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
            lastAction = "ENABLE ACCESSIBILITY FIRST"
            return
        }

        GameDecisionEngine.reset()

        running = true
        lastAction = "BOT STARTED"

        handler.post(loop)
    }

    fun stop() {
        running = false
        handler.removeCallbacks(loop)
        GameDecisionEngine.reset()
        lastAction = "BOT STOPPED"
    }
}
