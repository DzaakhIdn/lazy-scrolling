package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import com.example.data.ScrollAction
import com.example.data.ScrollDistance

/**
 * Dispatches smooth system-wide vertical scroll swipes when triggered by
 * camera hand gestures. Does NOT read window content or keystrokes.
 */
class GestureScrollAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        private var instance: GestureScrollAccessibilityService? = null

        fun isConnected(): Boolean = instance != null

        fun performScroll(action: ScrollAction, distance: ScrollDistance): Boolean {
            val service = instance ?: return false
            return service.dispatchScrollGesture(action, distance)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        GestureRuntimeBus.setAccessibilityConnected(true)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally unused — we never inspect screen content.
    }

    override fun onInterrupt() {
        // No continuous feedback to interrupt.
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
        GestureRuntimeBus.setAccessibilityConnected(false)
    }

    private fun dispatchScrollGesture(action: ScrollAction, distance: ScrollDistance): Boolean {
        val metrics = resources.displayMetrics
        val screenWidth = metrics.widthPixels.toFloat()
        val screenHeight = metrics.heightPixels.toFloat()
        if (screenWidth <= 0f || screenHeight <= 0f) return false

        val swipeLength = screenHeight * distance.screenFraction
        val centerX = screenWidth * 0.52f
        val startY: Float
        val endY: Float

        when (action) {
            // Scrolling content DOWN means finger swipes UP on screen
            ScrollAction.SCROLL_DOWN -> {
                startY = (screenHeight * 0.5f + swipeLength * 0.5f).coerceAtMost(screenHeight * 0.88f)
                endY = (screenHeight * 0.5f - swipeLength * 0.5f).coerceAtLeast(screenHeight * 0.14f)
            }
            // Scrolling content UP means finger swipes DOWN on screen
            ScrollAction.SCROLL_UP -> {
                startY = (screenHeight * 0.5f - swipeLength * 0.5f).coerceAtLeast(screenHeight * 0.14f)
                endY = (screenHeight * 0.5f + swipeLength * 0.5f).coerceAtMost(screenHeight * 0.88f)
            }
        }

        val path = Path().apply {
            moveTo(centerX, startY)
            lineTo(centerX, endY)
        }

        val durationMs = when (distance) {
            ScrollDistance.SHORT -> 260L
            ScrollDistance.MEDIUM -> 310L
            ScrollDistance.LONG -> 360L
        }

        val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return dispatchGesture(gesture, null, null)
    }
}
