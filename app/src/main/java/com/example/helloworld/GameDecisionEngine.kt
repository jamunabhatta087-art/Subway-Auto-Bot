
package com.example.helloworld

enum class BotMove {
    LEFT,
    RIGHT,
    JUMP,
    SLIDE,
    NONE
}

object GameDecisionEngine {

    private var currentLane = 1
    private var lastMoveTime = 0L

    private const val DANGER_THRESHOLD = 0.04f
    private const val MID_DANGER_THRESHOLD = 0.025f
    private const val FAR_DANGER_THRESHOLD = 0.035f
    private const val COOLDOWN_MS = 900L

    @Synchronized
    fun decide(frame: ScanFrame): BotMove {
        val now = System.currentTimeMillis()

        if (now - lastMoveTime < COOLDOWN_MS) {
            return BotMove.NONE
        }

        if (frame.lanes.size != 3) {
            return BotMove.NONE
        }

        val current = frame.lanes[currentLane]

        val danger =
            current.redNear > DANGER_THRESHOLD ||
            current.redMid > MID_DANGER_THRESHOLD ||
            current.redFar > FAR_DANGER_THRESHOLD

        if (!danger) {
            return BotMove.NONE
        }

        val oldLane = currentLane

        val candidates = listOf(oldLane - 1, oldLane + 1)
            .filter { it in 0..2 }
            .filter { lane ->
                val reading = frame.lanes[lane]

                reading.redNear <= DANGER_THRESHOLD &&
                reading.redMid <= MID_DANGER_THRESHOLD
            }

        if (candidates.isEmpty()) {
            return BotMove.NONE
        }

        val safest = candidates.maxByOrNull { lane ->
            val reading = frame.lanes[lane]

            val hazard =
                reading.redNear * 2f +
                reading.redMid * 1.5f +
                reading.redFar

            val coins =
                reading.goldMid * 0.3f +
                reading.goldNear * 0.1f

            -hazard + coins
        } ?: return BotMove.NONE

        currentLane = safest
        lastMoveTime = now

        return if (safest < oldLane) {
            BotMove.LEFT
        } else {
            BotMove.RIGHT
        }
    }

    @Synchronized
    fun reset() {
        currentLane = 1
        lastMoveTime = 0L
    }
}
