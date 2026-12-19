package com.example.helloworld

enum class BotMove {
    LEFT,
    RIGHT,
    NONE
}

object GameDecisionEngine {

    private var currentLane = 1
    private var lastMoveTime = 0L

    private const val DANGER_THRESHOLD = 0.04f
    private const val MID_DANGER_THRESHOLD = 0.025f
    private const val COOLDOWN_MS = 1000L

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
            current.redMid > MID_DANGER_THRESHOLD

        if (!danger) return BotMove.NONE

        // Only consider adjacent lanes.
        val candidates = listOf(currentLane - 1, currentLane + 1)
            .filter { it in 0..2 }
            .filter {
                frame.lanes[it].redNear <= DANGER_THRESHOLD &&
                frame.lanes[it].redMid <= MID_DANGER_THRESHOLD
            }

        if (candidates.isEmpty()) return BotMove.NONE

        val safest = candidates.minByOrNull {
            frame.lanes[it].redNear + frame.lanes[it].redMid
        } ?: return BotMove.NONE

        currentLane = safest
        lastMoveTime = now

        return if (safest < currentLane + 1 && safest == 0) {
            BotMove.LEFT
        } else if (safest > 0) {
            BotMove.RIGHT
        } else {
            BotMove.NONE
        }
    }

    @Synchronized
    fun reset() {
        currentLane = 1
        lastMoveTime = 0L
    }
}
