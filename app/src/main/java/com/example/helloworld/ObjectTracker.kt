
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

    private const val MAX_DISTANCE_Y = 150
    private const val MAX_DISTANCE_X = 160
    private const val MAX_AGE_MS = 900L

    @Synchronized
    fun update(objects: List<DetectedObject>): List<TrackedObject> {

        val now = System.currentTimeMillis()

        tracks.removeAll {
            now - it.lastSeen > MAX_AGE_MS
        }

        val usedTracks = mutableSetOf<Long>()
        val updated = mutableListOf<TrackedObject>()

        for (obj in objects) {

            val match = tracks
                .filter { it.id !in usedTracks }
                .filter { it.kind == obj.kind }
                .filter {
                    abs(it.centerY - obj.centerY) <= MAX_DISTANCE_Y &&
                    abs(it.centerX - obj.centerX) <= MAX_DISTANCE_X
                }
                .minByOrNull {
                    abs(it.centerY - obj.centerY) +
                    abs(it.centerX - obj.centerX)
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

                usedTracks.add(match.id)

                val elapsed = (
                    now - match.lastSeen
                ).coerceAtLeast(1L)

                val velocity = (
                    (obj.centerY - match.centerY).toFloat() /
                    elapsed.toFloat()
                ) * 1000f

                updated.add(
                    TrackedObject(
                        id = match.id,
                        kind = obj.kind,
                        lane = obj.lane,
                        centerX = obj.centerX,
                        centerY = obj.centerY,
                        width = obj.width,
                        height = obj.height,
                        velocityY = velocity,
                        approaching = velocity > 15f,
                        lastSeen = now
                    )
                )
            }
        }

        tracks.removeAll {
            it.id in usedTracks
        }

        tracks.addAll(updated)

        return tracks.toList()
    }

    @Synchronized
    fun reset() {
        tracks.clear()
        nextId = 1L
    }
}
