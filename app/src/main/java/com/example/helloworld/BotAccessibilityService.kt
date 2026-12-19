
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

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // We'll add game detection later.
    }

    override fun onInterrupt() {
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    fun swipe(
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float
    ) {
        val path = Path().apply {
            moveTo(startX, startY)
            lineTo(endX, endY)
        }

        val gesture = GestureDescription.Builder()
            .addStroke(
                GestureDescription.StrokeDescription(
                    path, 0, 250
                )
            )
            .build()

        dispatchGesture(gesture, null, null)
    }

    fun swipeLeft() {
        val w = resources.displayMetrics.widthPixels.toFloat()
        val h = resources.displayMetrics.heightPixels.toFloat()
        swipe(w * 0.75f, h * 0.5f, w * 0.25f, h * 0.5f)
    }

    fun swipeRight() {
        val w = resources.displayMetrics.widthPixels.toFloat()
        val h = resources.displayMetrics.heightPixels.toFloat()
        swipe(w * 0.25f, h * 0.5f, w * 0.75f, h * 0.5f)
    }

    fun swipeUp() {
        val w = resources.displayMetrics.widthPixels.toFloat()
        val h = resources.displayMetrics.heightPixels.toFloat()
        swipe(w * 0.5f, h * 0.75f, w * 0.5f, h * 0.3f)
    }

    fun swipeDown() {
        val w = resources.displayMetrics.widthPixels.toFloat()
        val h = resources.displayMetrics.heightPixels.toFloat()
        swipe(w * 0.5f, h * 0.3f, w * 0.5f, h * 0.75f)
    }
}
