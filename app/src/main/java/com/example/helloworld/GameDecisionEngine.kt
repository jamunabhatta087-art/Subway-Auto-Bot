package com.example.helloworld

enum class BotMove {
    LEFT,
    RIGHT,
    NONE
}

object GameDecisionEngine {

    private var currentLane = 1
    private var lastMoveTime = 0L

    private const val DANGER_THRESHOLD = 0.025f
    private const val COOLDOWN_MS = 1000L

    @Synchronized
    fun decide(frame: ScanFrame): BotMove {

        val now = System.currentTimeMillis()

        if (now - lastMoveTime < COOLDOWN_MS) {
            return BotMove.NONE
        }

        val lanes = frame.lanes

        if (lanes.size != 3) return BotMove.NONE

        val current = lanes[currentLane]

        // Avoid a lane with a strong near-screen red signal.
        if (current.redNear > DANGER_THRESHOLD) {

            val candidates = (0..2)
                .filter { it != currentLane }
                .filter { lanes[it].redNear <= DANGER_THRESHOLD }

            if (candidates.isEmpty()) return BotMove.NONE

            val safest = candidates.minByOrNull {
                lanes[it].redNear
            } ?: return BotMove.NONE

            currentLane = safest
            lastMoveTime = now

            return if (safest < 1) BotMove.LEFT else BotMove.RIGHT
        }

        return BotMove.NONE
    }

    @Synchronized
    fun reset() {
        currentLane = 1
        lastMoveTime = 0L
    }
}
