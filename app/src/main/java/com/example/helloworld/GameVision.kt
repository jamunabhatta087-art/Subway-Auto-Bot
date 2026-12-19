package com.example.helloworld

import android.graphics.Color
import android.media.Image

data class LaneReading(
    val goldFar: Float,
    val goldNear: Float,
    val redFar: Float,
    val redNear: Float
)

data class ScanFrame(
    val lanes: List<LaneReading>
)

object GameVision {

    @Volatile
    var latest = ScanFrame(
        List(3) { LaneReading(0f, 0f, 0f, 0f) }
    )

    @Volatile
    var lastReport = "Waiting for game screen"

    fun analyze(image: Image) {
        val plane = image.planes[0]
        val buffer = plane.buffer
        val width = image.width
        val height = image.height
        val rowStride = plane.rowStride
        val pixelStride = plane.pixelStride

        val gold = Array(3) { IntArray(2) }
        val red = Array(3) { IntArray(2) }
        val samples = Array(3) { IntArray(2) }

        val hsv = FloatArray(3)

        for (y in (height * 0.45f).toInt() until
                (height * 0.85f).toInt() step 8) {

            val band = if (y < height * 0.65f) 0 else 1

            for (x in 0 until width step 8) {

                val lane = (x * 3 / width).coerceIn(0, 2)
                val index = y * rowStride + x * pixelStride

                if (index + 2 >= buffer.limit()) continue

                val r = buffer.get(index).toInt() and 255
                val g = buffer.get(index + 1).toInt() and 255
                val b = buffer.get(index + 2).toInt() and 255

                Color.RGBToHSV(r, g, b, hsv)

                samples[lane][band]++

                val hue = hsv[0]
                val saturation = hsv[1]
                val value = hsv[2]

                if (hue in 20f..55f &&
                    saturation > 0.35f &&
                    value > 0.45f
                ) {
                    gold[lane][band]++
                }

                if ((hue < 15f || hue > 345f) &&
                    saturation > 0.45f &&
                    value > 0.35f
                ) {
                    red[lane][band]++
                }
            }
        }

        fun ratio(count: Int, total: Int): Float {
            return if (total == 0) 0f else count.toFloat() / total
        }

        val readings = (0..2).map { lane ->
            LaneReading(
                ratio(gold[lane][0], samples[lane][0]),
                ratio(gold[lane][1], samples[lane][1]),
                ratio(red[lane][0], samples[lane][0]),
                ratio(red[lane][1], samples[lane][1])
            )
        }

        latest = ScanFrame(readings)

        lastReport = readings.mapIndexed { index, reading ->
            val names = listOf("LEFT", "MIDDLE", "RIGHT")
            "${names[index]}: gold ${"%.3f".format(reading.goldNear)}, " +
                "red ${"%.3f".format(reading.redNear)}"
        }.joinToString("\n")
    }
}
