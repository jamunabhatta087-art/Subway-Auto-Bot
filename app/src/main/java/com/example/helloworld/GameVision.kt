
package com.example.helloworld

import android.graphics.Color
import android.media.Image
import java.util.ArrayDeque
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

        if (width <= 0 || height <= 0 || pixelStride < 3) return

        val startY = (height * 0.30f).toInt()
        val endY = (height * 0.90f).toInt()

        val rows = (endY - startY + STEP - 1) / STEP
        val cols = (width + STEP - 1) / STEP

        if (rows <= 0 || cols <= 0) return

        val goldMask = Array(rows) { BooleanArray(cols) }
        val hazardMask = Array(rows) { BooleanArray(cols) }

        val gold = Array(3) { IntArray(3) }
        val hazards = Array(3) { IntArray(3) }
        val samples = Array(3) { IntArray(3) }

        val hsv = FloatArray(3)

        fun laneAt(x: Int, y: Int): Int {
            val progress = (
                (y.toFloat() / height - 0.30f) / 0.60f
            ).coerceIn(0f, 1f)

            val spread = width * 0.34f * progress

            return (0..2).minByOrNull { lane ->
                abs(
                    x - (width * 0.5f + (lane - 1) * spread)
                )
            } ?: 1
        }

        for (row in 0 until rows) {

            val y = startY + row * STEP

            val zone = when {
                y < height * 0.53f -> 0
                y < height * 0.71f -> 1
                else -> 2
            }

            for (col in 0 until cols) {

                val x = col * STEP
                if (x >= width) continue

                val index = y * rowStride + x * pixelStride

                if (index < 0 || index + 2 >= buffer.limit()) continue

                val r = buffer.get(index).toInt() and 255
                val g = buffer.get(index + 1).toInt() and 255
                val b = buffer.get(index + 2).toInt() and 255

                Color.RGBToHSV(r, g, b, hsv)

                val hue = hsv[0]
                val saturation = hsv[1]
                val value = hsv[2]

                val isGold =
                    hue in 36f..62f &&
                    saturation > 0.48f &&
                    value > 0.48f

                val isHazard =
                    hue in 5f..35f &&
                    saturation > 0.58f &&
                    value in 0.28f..0.94f

                goldMask[row][col] = isGold
                hazardMask[row][col] = isHazard

                val lane = laneAt(x, y)

                samples[lane][zone]++

                if (isGold) gold[lane][zone]++
                if (isHazard) hazards[lane][zone]++
            }
        }

        val detected = mutableListOf<DetectedObject>()

        fun findObjects(
            mask: Array<BooleanArray>,
            coins: Boolean
        ) {

            val visited = Array(rows) { BooleanArray(cols) }
            val queue = ArrayDeque<Int>()

            for (row in 0 until rows) {
                for (col in 0 until cols) {

                    if (!mask[row][col] || visited[row][col]) continue

                    queue.clear()
                    queue.add(row * cols + col)
                    visited[row][col] = true

                    var minRow = row
                    var maxRow = row
                    var minCol = col
                    var maxCol = col
                    var area = 0

                    while (queue.isNotEmpty()) {

                        val position = queue.removeFirst()
                        val currentRow = position / cols
                        val currentCol = position % cols

                        area++

                        minRow = minOf(minRow, currentRow)
                        maxRow = maxOf(maxRow, currentRow)
                        minCol = minOf(minCol, currentCol)
                        maxCol = maxOf(maxCol, currentCol)

                        for (dr in -1..1) {
                            for (dc in -1..1) {

                                if (dr == 0 && dc == 0) continue

                                val nr = currentRow + dr
                                val nc = currentCol + dc

                                if (nr !in 0 until rows ||
                                    nc !in 0 until cols) continue

                                if (!visited[nr][nc] && mask[nr][nc]) {
                                    visited[nr][nc] = true
                                    queue.add(nr * cols + nc)
                                }
                            }
                        }
                    }

                    if (area < 4) continue

                    val objectWidth = (maxCol - minCol + 1) * STEP
                    val objectHeight = (maxRow - minRow + 1) * STEP

                    val centerX = ((minCol + maxCol) / 2) * STEP
                    val centerY =
                        startY + ((minRow + maxRow) / 2) * STEP

                    val aspect = objectWidth.toFloat() /
                        objectHeight.coerceAtLeast(1)

                    val boxCells =
                        (maxCol - minCol + 1) *
                        (maxRow - minRow + 1)

                    val fillRatio = area.toFloat() /
                        boxCells.coerceAtLeast(1)

                    val kind = if (coins) {

                        if (aspect !in 0.45f..1.9f || area < 4) {
                            continue
                        }

                        ObjectKind.COIN

                    } else {

                        when {
                            objectHeight > height * 0.075f &&
                            objectHeight > objectWidth * 1.15f ->
                                ObjectKind.TRAIN_LIKE

                            aspect >= 1.8f &&
                            objectWidth > width * 0.07f &&
                            fillRatio > 0.20f &&
                            centerY > height * 0.68f ->
                                ObjectKind.JUMP_BARRIER

                            aspect >= 1.8f &&
                            objectWidth > width * 0.07f &&
                            fillRatio > 0.20f ->
                                ObjectKind.SLIDE_BARRIER

                            else ->
                                ObjectKind.UNKNOWN_HAZARD
                        }
                    }

                    detected.add(
                        DetectedObject(
                            kind = kind,
                            lane = laneAt(centerX, centerY),
                            centerX = centerX,
                            centerY = centerY,
                            width = objectWidth,
                            height = objectHeight,
                            area = area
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
                goldFar = ratio(gold[lane][0], samples[lane][0]),
                goldMid = ratio(gold[lane][1], samples[lane][1]),
                goldNear = ratio(gold[lane][2], samples[lane][2]),
                redFar = ratio(hazards[lane][0], samples[lane][0]),
                redMid = ratio(hazards[lane][1], samples[lane][1]),
                redNear = ratio(hazards[lane][2], samples[lane][2])
            )
        }

        val tracked = ObjectTracker.update(detected)

        latest = ScanFrame(
            lanes = readings,
            objects = detected,
            trackedObjects = tracked,
            screenHeight = height
        )

        val laneNames = listOf("LEFT", "MIDDLE", "RIGHT")

        val laneReport = readings.mapIndexed { index, reading ->
            "${laneNames[index]} | " +
            "Hazard F:${"%.2f".format(reading.redFar)} " +
            "M:${"%.2f".format(reading.redMid)} " +
            "N:${"%.2f".format(reading.redNear)} | " +
            "Coins F:${"%.2f".format(reading.goldFar)} " +
            "M:${"%.2f".format(reading.goldMid)} " +
            "N:${"%.2f".format(reading.goldNear)}"
        }

        val objectReport = tracked
            .take(12)
            .joinToString("\n") {
                "${it.kind} | Lane ${it.lane + 1} | " +
                "Y ${it.centerY} | " +
                "Speed ${"%.1f".format(it.velocityY)} px/s"
            }

        lastReport =
            laneReport.joinToString("\n") +
            "\n\nOBJECTS:\n" +
            if (objectReport.isEmpty()) {
                "No objects detected"
            } else {
                objectReport
            }
    }
}
