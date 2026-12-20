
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
    private var lastObstacleId = -1L

    private const val MOVE_COOLDOWN = 650L
    private const val PLAYER_POSITION = 0.78f
    private const val DANGER_TIME = 1.65f
    private const val ACTION_TIME = 0.75f

    @Synchronized
    fun decide(frame: ScanFrame): BotMove {

        val now = System.currentTimeMillis()

        if (now - lastMoveTime < MOVE_COOLDOWN) {
            return BotMove.NONE
        }

        if (frame.lanes.size != 3 || frame.screenHeight <= 0) {
            return BotMove.NONE
        }

        val playerY = frame.screenHeight * PLAYER_POSITION

        val hazards = frame.trackedObjects.filter {
            it.kind != ObjectKind.COIN &&
            it.lastSeen > now - 350L &&
            it.approaching &&
            it.velocityY > 20f
        }

        fun timeToCollision(obj: TrackedObject): Float {
            return (playerY - obj.centerY).toFloat() /
                obj.velocityY
        }

        val currentThreats = hazards
            .filter { it.lane == currentLane }
            .filter {
                timeToCollision(it) in 0f..DANGER_TIME
            }
            .sortedBy { timeToCollision(it) }

        if (currentThreats.isEmpty()) {
            return BotMove.NONE
        }

        val threat = currentThreats.first()

        val candidates = listOf(currentLane - 1, currentLane + 1)
            .filter { it in 0..2 }

        val safeLanes = candidates.filter { lane ->
            hazards.none {
                it.lane == lane &&
                timeToCollision(it) in 0f..DANGER_TIME
            }
        }

        if (safeLanes.isNotEmpty()) {

            val safest = safeLanes.maxByOrNull { lane ->

                val reading = frame.lanes[lane]

                val dangerPenalty = hazards
                    .filter { it.lane == lane }
                    .sumOf {
                        val time = timeToCollision(it)
                        if (time > 0f) {
                            (1.0 / (time + 0.2f)).toDouble()
                        } else {
                            0.0
                        }
                    }

                reading.goldMid * 2f +
                reading.goldNear -
                dangerPenalty.toFloat()
            } ?: return BotMove.NONE

            val oldLane = currentLane

            currentLane = safest
            lastMoveTime = now
            lastObstacleId = threat.id

            return if (safest < oldLane) {
                BotMove.LEFT
            } else {
                BotMove.RIGHT
            }
        }

        if (threat.id == lastObstacleId) {
            return BotMove.NONE
        }

        val collisionTime = timeToCollision(threat)

        when (threat.kind) {

            ObjectKind.JUMP_BARRIER -> {
                if (collisionTime in 0.25f..ACTION_TIME) {
                    lastMoveTime = now
                    lastObstacleId = threat.id
                    return BotMove.JUMP
                }
            }

            ObjectKind.SLIDE_BARRIER -> {
                if (collisionTime in 0.25f..ACTION_TIME) {
                    lastMoveTime = now
                    lastObstacleId = threat.id
                    return BotMove.SLIDE
                }
            }

            ObjectKind.BARRIER_LIKE -> {
                if (collisionTime in 0.25f..ACTION_TIME) {
                    lastMoveTime = now
                    lastObstacleId = threat.id
                    return BotMove.JUMP
                }
            }

            else -> {}
        }

        return BotMove.NONE
    }

    @Synchronized
    fun reset() {
        currentLane = 1
        lastMoveTime = 0L
        lastObstacleId = -1L
        ObjectTracker.reset()
    }
}
