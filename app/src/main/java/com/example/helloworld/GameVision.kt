package com.example.helloworld

import android.graphics.Color
import android.media.Image

object GameVision {

    @Volatile
    var lastReport: String = "Waiting for game screen"

    fun analyze(image: Image) {
        val plane = image.planes[0]
        val buffer = plane.buffer
        val width = image.width
        val height = image.height
        val rowStride = plane.rowStride
        val pixelStride = plane.pixelStride

        val hsv = FloatArray(3)
        val gold = IntArray(3)
        val red = IntArray(3)
        val samples = IntArray(3)

        val startY = (height * 0.35f).toInt()
        val endY = (height * 0.85f).toInt()

        for (y in startY until endY step 8) {
            for (x in 0 until width step 8) {

                val lane = (x * 3 / width).coerceIn(0, 2)
                val index = y * rowStride + x * pixelStride

                if (index + 2 >= buffer.limit()) continue

                val r = buffer.get(index).toInt() and 0xFF
                val g = buffer.get(index + 1).toInt() and 0xFF
                val b = buffer.get(index + 2).toInt() and 0xFF

                Color.RGBToHSV(r, g, b, hsv)

                samples[lane]++

                val hue = hsv[0]
                val saturation = hsv[1]
                val value = hsv[2]

                if (hue in 20f..55f &&
                    saturation > 0.35f &&
                    value > 0.45f
                ) {
                    gold[lane]++
                }

                if ((hue < 15f || hue > 345f) &&
                    saturation > 0.45f &&
                    value > 0.35f
                ) {
                    red[lane]++
                }
            }
        }

        lastReport =
            "LEFT: gold ${gold[0]}, red ${red[0]}\n" +
            "MIDDLE: gold ${gold[1]}, red ${red[1]}\n" +
            "RIGHT: gold ${gold[2]}, red ${red[2]}"
    }
}
