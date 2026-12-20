
package com.example.helloworld

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent

class BotAccessibilityService : AccessibilityService() {

    companion object {
        var instance: BotAccessibilityService? = null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    fun swipe(
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        duration: Long = 180L
    ) {
        val path = Path().apply {
            moveTo(x1, y1)
            lineTo(x2, y2)
        }

        val gesture = GestureDescription.Builder()
            .addStroke(
                GestureDescription.StrokeDescription(
                    path,
                    0,
                    duration
                )
            )
            .build()

        dispatchGesture(gesture, null, null)
    }

    private fun dimensions(): Pair<Float, Float> {
        return Pair(
            resources.displayMetrics.widthPixels.toFloat(),
            resources.displayMetrics.heightPixels.toFloat()
        )
    }

    fun swipeLeft() {
        val (w, h) = dimensions()
        swipe(w * 0.75f, h * 0.55f, w * 0.25f, h * 0.55f)
    }

    fun swipeRight() {
        val (w, h) = dimensions()
        swipe(w * 0.25f, h * 0.55f, w * 0.75f, h * 0.55f)
    }

    fun jump() {
        val (w, h) = dimensions()
        swipe(w * 0.5f, h * 0.75f, w * 0.5f, h * 0.30f, 160L)
    }

    fun slide() {
        val (w, h) = dimensions()
        swipe(w * 0.5f, h * 0.30f, w * 0.5f, h * 0.75f, 160L)
    }
}
