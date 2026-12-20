
package com.example.helloworld

import android.graphics.Color
import android.media.Image
import kotlin.math.abs

enum class ObjectKind {
    COIN,
    TRAIN_LIKE,
    JUMP_BARRIER,
    SLIDE_BARRIER,
    BARRIER_LIKE,
    UNKNOWN_HAZARD
}

data class DetectedObject(
    val kind: ObjectKind,
    val lane: Int,
    val centerX: Int,
    val centerY: Int,
    val width: Int,
    val height: Int,
    val area: Int
)

data class LaneReading(
    val goldFar: Float,
    val goldMid: Float,
    val goldNear: Float,
    val redFar: Float,
    val redMid: Float,
    val redNear: Float
)

data class ScanFrame(
    val lanes: List<LaneReading>,
    val objects: List<DetectedObject> = emptyList(),
    val trackedObjects: List<TrackedObject> = emptyList(),
    val screenHeight: Int = 0
)

object GameVision {

    @Volatile
    var latest = ScanFrame(
        List(3) { LaneReading(0f, 0f, 0f, 0f, 0f, 0f) }
    )

    @Volatile
    var lastReport = "Waiting for game screen"

    private const val STEP = 6

    fun analyze(image: Image) {

        val plane = image.planes[0]
        val buffer = plane.buffer.duplicate()

        val width = image.width
        val height = image.height

        val rowStride = plane.rowStride
        val pixelStride = plane.pixelStride

        val startY = (height * 0.32f).toInt()
        val endY = (height * 0.88f).toInt()

        val rows = (endY - startY + STEP - 1) / STEP
        val cols = (width + STEP - 1) / STEP

        val goldMask = Array(rows) { BooleanArray(cols) }
        val hazardMask = Array(rows) { BooleanArray(cols) }

        val gold = Array(3) { IntArray(3) }
        val hazards = Array(3) { IntArray(3) }
        val samples = Array(3) { IntArray(3) }

        val hsv = FloatArray(3)

        for (row in 0 until rows) {

            val y = startY + row * STEP

            val progress = (
                (y.toFloat() / height - 0.36f) / 0.58f
            ).coerceIn(0f, 1f)

            val spread = width * 0.34f * progress

            val zone = when {
                y < height * 0.50f -> 0
                y < height * 0.70f -> 1
                else -> 2
            }

            for (col in 0 until cols) {

                val x = col * STEP

                if (x >= width) continue

                val index = y * rowStride + x * pixelStride

                if (index + 2 >= buffer.limit()) continue

                val r = buffer.get(index).toInt() and 255
                val g = buffer.get(index + 1).toInt() and 255
                val b = buffer.get(index + 2).toInt() and 255

                Color.RGBToHSV(r, g, b, hsv)

                val hue = hsv[0]
                val saturation = hsv[1]
                val value = hsv[2]

                val isGold =
                    hue in 38f..60f &&
                    saturation > 0.40f &&
                    value > 0.45f

                val isHazard =
                    (hue < 35f || hue > 345f) &&
                    saturation > 0.45f &&
                    value > 0.30f

                goldMask[row][col] = isGold
                hazardMask[row][col] = isHazard

                var nearestLane = 0
                var nearestDistance = Float.MAX_VALUE

                for (lane in 0..2) {

                    val center =
                        width * 0.5f + (lane - 1) * spread

                    val distance = abs(x - center)

                    if (distance < nearestDistance) {
                        nearestDistance = distance
                        nearestLane = lane
                    }
                }

                val radius = (spread * 0.38f).coerceAtLeast(12f)

                if (nearestDistance <= radius) {
                    samples[nearestLane][zone]++

                    if (isGold) gold[nearestLane][zone]++
                    if (isHazard) hazards[nearestLane][zone]++
                }
            }
        }

        val detected = mutableListOf<DetectedObject>()

        fun findObjects(
            mask: Array<BooleanArray>,
            isCoin: Boolean
        ) {

            val visited = Array(rows) { BooleanArray(cols) }

            for (row in 0 until rows) {
                for (col in 0 until cols) {

                    if (!mask[row][col] || visited[row][col]) continue

                    val queue = ArrayDeque<Pair<Int, Int>>()

                    queue.add(row to col)
                    visited[row][col] = true

                    var minRow = row
                    var maxRow = row
                    var minCol = col
                    var maxCol = col
                    var area = 0

                    while (queue.isNotEmpty()) {

                        val (r, c) = queue.removeFirst()
                        area++

                        minRow = minOf(minRow, r)
                        maxRow = maxOf(maxRow, r)
                        minCol = minOf(minCol, c)
                        maxCol = maxOf(maxCol, c)

                        for (dr in -1..1) {
                            for (dc in -1..1) {

                                if (dr == 0 && dc == 0) continue

                                val nr = r + dr
                                val nc = c + dc

                                if (nr !in 0 until rows ||
                                    nc !in 0 until cols) continue

                                if (!visited[nr][nc] &&
                                    mask[nr][nc]
                                ) {
                                    visited[nr][nc] = true
                                    queue.add(nr to nc)
                                }
                            }
                        }
                    }

                    if (area < 3) continue

                    val objectWidth =
                        (maxCol - minCol + 1) * STEP

                    val objectHeight =
                        (maxRow - minRow + 1) * STEP

                    val centerX =
                        ((minCol + maxCol) / 2) * STEP

                    val centerY =
                        startY + ((minRow + maxRow) / 2) * STEP

                    val progress = (
                        (centerY.toFloat() / height - 0.36f) / 0.58f
                    ).coerceIn(0f, 1f)

                    val spread = width * 0.34f * progress

                    val lane = (0..2).minByOrNull {
                        abs(
                            centerX -
                            (width * 0.5f + (it - 1) * spread)
                        )
                    } ?: 1

                    val kind = if (isCoin) {
                        ObjectKind.COIN
                    } else {
                        val aspect =
                            objectWidth.toFloat() /
                            objectHeight.coerceAtLeast(1)

                        when {
                            aspect >= 2.2f ->
                                ObjectKind.BARRIER_LIKE

                            objectHeight >= objectWidth * 1.2f ->
                                ObjectKind.TRAIN_LIKE

                            else ->
                                ObjectKind.UNKNOWN_HAZARD
                        }
                    }

                    detected.add(
                        DetectedObject(
                            kind,
                            lane,
                            centerX,
                            centerY,
                            objectWidth,
                            objectHeight,
                            area
                        )
                    )
                }
            }
        }

        findObjects(goldMask, true)
        findObjects(hazardMask, false)

        fun ratio(count: Int, total: Int): Float {
            return if (total == 0) 0f
            else count.toFloat() / total
        }

        val readings = (0..2).map { lane ->
            LaneReading(
                ratio(gold[lane][0], samples[lane][0]),
                ratio(gold[lane][1], samples[lane][1]),
                ratio(gold[lane][2], samples[lane][2]),
                ratio(hazards[lane][0], samples[lane][0]),
                ratio(hazards[lane][1], samples[lane][1]),
                ratio(hazards[lane][2], samples[lane][2])
            )
        }

        val trackedObjects = ObjectTracker.update(detected)

latest = ScanFrame(readings, detected, trackedObjects, height)

        val names = listOf("LEFT", "MIDDLE", "RIGHT")

        val laneReport = readings.mapIndexed { index, reading ->
            "${names[index]}\n" +
            "Hazard: F ${"%.2f".format(reading.redFar)} " +
            "M ${"%.2f".format(reading.redMid)} " +
            "N ${"%.2f".format(reading.redNear)}\n" +
            "Coins: F ${"%.2f".format(reading.goldFar)} " +
            "M ${"%.2f".format(reading.goldMid)} " +
            "N ${"%.2f".format(reading.goldNear)}"
        }

        val objectReport = trackedObjects
            .take(12)
            .joinToString("\n") {
                "${it.kind} | Lane ${it.lane + 1} | Y ${it.centerY}"
            }

        lastReport =
            laneReport.joinToString("\n\n") +
            "\n\nOBJECTS:\n" +
            if (objectReport.isEmpty()) "No objects detected"
            else objectReport
    }
}
