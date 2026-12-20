
package com.example.helloworld

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.util.DisplayMetrics
import android.view.accessibility.AccessibilityEvent

class BotAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: BotAccessibilityService? = null
    }

    @Volatile
    private var gestureInProgress = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {
        gestureInProgress = false
    }

    private fun screenSize(): Pair<Float, Float> {
        val metrics = DisplayMetrics()

        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getRealMetrics(metrics)

        return Pair(
            metrics.widthPixels.toFloat(),
            metrics.heightPixels.toFloat()
        )
    }

    fun swipe(
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        duration: Long = 180L
    ): Boolean {

        if (gestureInProgress) return false

        val path = Path().apply {
            moveTo(x1, y1)
            lineTo(x2, y2)
        }

        val gesture = GestureDescription.Builder()
            .addStroke(
                GestureDescription.StrokeDescription(
                    path,
                    0,
                    duration.coerceIn(80L, 500L)
                )
            )
            .build()

        gestureInProgress = true

        val accepted = dispatchGesture(
            gesture,
            object : GestureResultCallback() {

                override fun onCompleted(
                    gestureDescription: GestureDescription?
                ) {
                    gestureInProgress = false
                }

                override fun onCancelled(
                    gestureDescription: GestureDescription?
                ) {
                    gestureInProgress = false
                }
            },
            null
        )

        if (!accepted) {
            gestureInProgress = false
        }

        return accepted
    }

    fun swipeLeft(): Boolean {
        val (w, h) = screenSize()
        return swipe(w * 0.75f, h * 0.55f, w * 0.25f, h * 0.55f)
    }

    fun swipeRight(): Boolean {
        val (w, h) = screenSize()
        return swipe(w * 0.25f, h * 0.55f, w * 0.75f, h * 0.55f)
    }

    fun jump(): Boolean {
        val (w, h) = screenSize()
        return swipe(w * 0.5f, h * 0.75f, w * 0.5f, h * 0.30f, 160L)
    }

    fun slide(): Boolean {
        val (w, h) = screenSize()
        return swipe(w * 0.5f, h * 0.30f, w * 0.5f, h * 0.75f, 160L)
    }

    override fun onDestroy() {
        gestureInProgress = false
        instance = null
        super.onDestroy()
    }
}
