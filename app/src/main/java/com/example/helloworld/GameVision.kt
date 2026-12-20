
package com.example.helloworld

import android.graphics.Color
import android.media.Image

data class LaneReading(
    val goldFar: Float,
    val goldMid: Float,
    val goldNear: Float,
    val redFar: Float,
    val redMid: Float,
    val redNear: Float
)

data class ScanFrame(
    val lanes: List<LaneReading>
)

object GameVision {

    @Volatile
    var latest = ScanFrame(
        List(3) { LaneReading(0f, 0f, 0f, 0f, 0f, 0f) }
    )

    @Volatile
    var lastReport = "Waiting for game screen"

    fun analyze(image: Image) {
        val plane = image.planes[0]
        val buffer = plane.buffer.duplicate()

        val width = image.width
        val height = image.height
        val rowStride = plane.rowStride
        val pixelStride = plane.pixelStride

        val gold = Array(3) { IntArray(3) }
        val hazards = Array(3) { IntArray(3) }
        val samples = Array(3) { IntArray(3) }

        val hsv = FloatArray(3)

        for (y in (height * 0.32f).toInt() until
                (height * 0.88f).toInt() step 6) {

            val progress = (
                (y.toFloat() / height - 0.36f) / 0.58f
            ).coerceIn(0f, 1f)

            val spread = width * 0.34f * progress
            val radius = (spread * 0.23f)
                .toInt().coerceAtLeast(8)

            val zone = when {
                y < height * 0.50f -> 0
                y < height * 0.70f -> 1
                else -> 2
            }

            for (lane in 0..2) {

                val center = (
                    width * 0.5f + (lane - 1) * spread
                ).toInt()

                val startX = (center - radius).coerceAtLeast(0)
                val endX = (center + radius).coerceAtMost(width - 1)

                for (x in startX..endX step 6) {

                    val index = y * rowStride + x * pixelStride

                    if (index + 2 >= buffer.limit()) continue

                    val r = buffer.get(index).toInt() and 255
                    val g = buffer.get(index + 1).toInt() and 255
                    val b = buffer.get(index + 2).toInt() and 255

                    Color.RGBToHSV(r, g, b, hsv)

                    samples[lane][zone]++

                    val hue = hsv[0]
                    val saturation = hsv[1]
                    val value = hsv[2]

                    // Gold/yellow coin-like colours
                    if (hue in 38f..60f &&
                        saturation > 0.40f &&
                        value > 0.45f
                    ) {
                        gold[lane][zone]++
                    }

                    // Red/orange obstacle-like colours
                    if ((hue < 35f || hue > 345f) &&
                        saturation > 0.45f &&
                        value > 0.30f
                    ) {
                        hazards[lane][zone]++
                    }
                }
            }
        }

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

        latest = ScanFrame(readings)

        val names = listOf("LEFT", "MIDDLE", "RIGHT")

        lastReport = readings.mapIndexed { index, reading ->
            "${names[index]}\n" +
            "Hazard: F ${"%.2f".format(reading.redFar)} " +
            "M ${"%.2f".format(reading.redMid)} " +
            "N ${"%.2f".format(reading.redNear)}\n" +
            "Coins: F ${"%.2f".format(reading.goldFar)} " +
            "M ${"%.2f".format(reading.goldMid)} " +
            "N ${"%.2f".format(reading.goldNear)}"
        }.joinToString("\n\n")
    }
}
