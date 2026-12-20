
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

    private const val COOLDOWN_MS = 700L
    private const val DANGER_TIME = 1.5f
    private const val PLAYER_POSITION = 0.78f

    @Synchronized
    fun decide(frame: ScanFrame): BotMove {

        val now = System.currentTimeMillis()

        if (now - lastMoveTime < COOLDOWN_MS) {
            return BotMove.NONE
        }

        if (frame.lanes.size != 3) {
            return BotMove.NONE
        }

        val height = frame.screenHeight

        if (height <= 0) {
            return fallbackDecision(frame)
        }

        val playerY = height * PLAYER_POSITION

        val hazards = frame.trackedObjects.filter {
            it.kind != ObjectKind.COIN &&
            it.lastSeen > now - 350L &&
            it.approaching &&
            it.velocityY > 15f
        }

        fun timeToPlayer(obj: TrackedObject): Float {
            return (playerY - obj.centerY).toFloat() /
                obj.velocityY
        }

        fun isDanger(obj: TrackedObject): Boolean {
            val time = timeToPlayer(obj)
            return time in 0f..DANGER_TIME
        }

        val currentDanger = hazards.filter {
            it.lane == currentLane && isDanger(it)
        }

        if (currentDanger.isEmpty()) {
            return BotMove.NONE
        }

        val candidates = listOf(currentLane - 1, currentLane + 1)
            .filter { it in 0..2 }

        val safeLanes = candidates.filter { lane ->
            hazards.none {
                it.lane == lane &&
                timeToPlayer(it) in 0f..2f
            }
        }

        if (safeLanes.isNotEmpty()) {

            val safest = safeLanes.maxByOrNull { lane ->
                val reading = frame.lanes[lane]

                reading.goldMid * 2f +
                reading.goldNear -
                hazards.filter { it.lane == lane }
                    .sumOf {
                        (1f / (timeToPlayer(it) + 0.2f)).toDouble()
                    }.toFloat()
            } ?: return BotMove.NONE

            val oldLane = currentLane
            currentLane = safest
            lastMoveTime = now

            return if (safest < oldLane) {
                BotMove.LEFT
            } else {
                BotMove.RIGHT
            }
        }

        val nearbyJumpBarrier = currentDanger.any {
            it.kind == ObjectKind.JUMP_BARRIER &&
            timeToPlayer(it) in 0f..0.85f
        }

        if (nearbyJumpBarrier) {
            lastMoveTime = now
            return BotMove.JUMP
        }

        val nearbySlideBarrier = currentDanger.any {
            it.kind == ObjectKind.SLIDE_BARRIER &&
            timeToPlayer(it) in 0f..0.85f
        }

        if (nearbySlideBarrier) {
            lastMoveTime = now
            return BotMove.SLIDE
        }

        return BotMove.NONE
    }

    private fun fallbackDecision(frame: ScanFrame): BotMove {

        val current = frame.lanes[currentLane]

        val danger =
            current.redNear > 0.04f ||
            current.redMid > 0.025f ||
            current.redFar > 0.035f

        if (!danger) return BotMove.NONE

        val candidates = listOf(currentLane - 1, currentLane + 1)
            .filter { it in 0..2 }
            .filter { lane ->
                val reading = frame.lanes[lane]
                reading.redNear <= 0.04f &&
                reading.redMid <= 0.025f
            }

        val safest = candidates.maxByOrNull { lane ->
            val reading = frame.lanes[lane]
            reading.goldMid + reading.goldNear -
                reading.redNear * 2f -
                reading.redMid * 1.5f
        } ?: return BotMove.NONE

        val oldLane = currentLane
        currentLane = safest
        lastMoveTime = System.currentTimeMillis()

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
        ObjectTracker.reset()
    }
}
