
package com.example.helloworld

import kotlin.math.abs

data class TrackedObject(
    val id: Long,
    val kind: ObjectKind,
    val lane: Int,
    val centerX: Int,
    val centerY: Int,
    val width: Int,
    val height: Int,
    val velocityY: Float,
    val approaching: Boolean,
    val lastSeen: Long
)

object ObjectTracker {

    private var nextId = 1L
    private val tracks = mutableListOf<TrackedObject>()

    private const val MAX_DISTANCE_Y = 170
    private const val MAX_DISTANCE_X = 170
    private const val MAX_AGE_MS = 650L

    @Synchronized
    fun update(objects: List<DetectedObject>): List<TrackedObject> {

        val now = System.currentTimeMillis()

        tracks.removeAll {
            now - it.lastSeen > MAX_AGE_MS
        }

        val usedIds = mutableSetOf<Long>()
        val updated = mutableListOf<TrackedObject>()

        for (obj in objects) {

            val match = tracks
                .filter { it.id !in usedIds }
                .filter { it.kind == obj.kind }
                .filter {
                    abs(it.centerY - obj.centerY) <= MAX_DISTANCE_Y &&
                    abs(it.centerX - obj.centerX) <= MAX_DISTANCE_X
                }
                .minByOrNull {
                    val lanePenalty =
                        if (it.lane == obj.lane) 0 else 35

                    abs(it.centerY - obj.centerY) +
                    abs(it.centerX - obj.centerX) +
                    lanePenalty
                }

            if (match == null) {

                updated.add(
                    TrackedObject(
                        id = nextId++,
                        kind = obj.kind,
                        lane = obj.lane,
                        centerX = obj.centerX,
                        centerY = obj.centerY,
                        width = obj.width,
                        height = obj.height,
                        velocityY = 0f,
                        approaching = false,
                        lastSeen = now
                    )
                )

            } else {

                usedIds.add(match.id)

                val elapsed = (
                    now - match.lastSeen
                ).coerceAtLeast(1L)

                val measuredVelocity =
                    ((obj.centerY - match.centerY).toFloat() /
                    elapsed.toFloat()) * 1000f

                val smoothedVelocity =
                    if (match.velocityY == 0f) {
                        measuredVelocity
                    } else {
                        match.velocityY * 0.65f +
                        measuredVelocity * 0.35f
                    }

                updated.add(
                    TrackedObject(
                        id = match.id,
                        kind = obj.kind,
                        lane = obj.lane,
                        centerX = obj.centerX,
                        centerY = obj.centerY,
                        width = obj.width,
                        height = obj.height,
                        velocityY = smoothedVelocity,
                        approaching = smoothedVelocity > 20f,
                        lastSeen = now
                    )
                )
            }
        }

        tracks.removeAll {
            it.id in usedIds
        }

        tracks.addAll(updated)

        tracks.removeAll {
            now - it.lastSeen > MAX_AGE_MS
        }

        return tracks.filter {
            now - it.lastSeen <= 350L
        }
    }

    @Synchronized
    fun reset() {
        tracks.clear()
        nextId = 1L
    }
}
