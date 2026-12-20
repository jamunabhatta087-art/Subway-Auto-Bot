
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

        if (!danger) {
            return BotMove.NONE
        }

        val oldLane = currentLane

        val candidates = listOf(oldLane - 1, oldLane + 1)
            .filter { it in 0..2 }
            .filter {
                frame.lanes[it].redNear <= DANGER_THRESHOLD &&
                frame.lanes[it].redMid <= MID_DANGER_THRESHOLD
            }

        if (candidates.isEmpty()) {
            return BotMove.NONE
        }

        val safest = candidates.minByOrNull {
            frame.lanes[it].redNear +
            frame.lanes[it].redMid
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
