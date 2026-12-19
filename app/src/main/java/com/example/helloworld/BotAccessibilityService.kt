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

    fun swipe(x1: Float, y1: Float, x2: Float, y2: Float) {
        val path = Path().apply {
            moveTo(x1, y1)
            lineTo(x2, y2)
        }

        val gesture = GestureDescription.Builder()
            .addStroke(
                GestureDescription.StrokeDescription(path, 0, 250)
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
        swipe(w * .75f, h * .5f, w * .25f, h * .5f)
    }

    fun swipeRight() {
        val (w, h) = dimensions()
        swipe(w * .25f, h * .5f, w * .75f, h * .5f)
    }

    fun jump() {
        val (w, h) = dimensions()
        swipe(w * .5f, h * .75f, w * .5f, h * .3f)
    }

    fun slide() {
        val (w, h) = dimensions()
        swipe(w * .5f, h * .3f, w * .5f, h * .75f)
    }
}
