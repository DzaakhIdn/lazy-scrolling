package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import com.example.data.ScrollAction
import com.example.data.ScrollDistance
import com.example.data.ScrollTargetApps

/**
 * Dispatches smooth system-wide vertical scroll swipes and center-screen double taps
 * (for liking Reels, TikTok, and YouTube Shorts). Does NOT read window content — only
 * checks event.packageName on window state changes for optional auto-standby.
 */
class GestureScrollAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        private var instance: GestureScrollAccessibilityService? = null

        fun isConnected(): Boolean = instance != null

        fun performAction(action: ScrollAction, distance: ScrollDistance): Boolean {
            val service = instance ?: return false
            return when (action) {
                ScrollAction.DOUBLE_TAP -> service.dispatchDoubleTapGesture()
                ScrollAction.SCROLL_DOWN, ScrollAction.SCROLL_UP ->
                    service.dispatchScrollGesture(action, distance)
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        GestureRuntimeBus.setAccessibilityConnected(true)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (ScrollTargetApps.shouldIgnoreTransientPackage(pkg)) return
        GestureRuntimeBus.updateForegroundPackage(pkg)
    }

    override fun onInterrupt() {
        // No continuous feedback to interrupt.
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
        GestureRuntimeBus.setAccessibilityConnected(false)
    }

    private fun dispatchDoubleTapGesture(): Boolean {
        val metrics = resources.displayMetrics
        val x = metrics.widthPixels * 0.50f
        val y = metrics.heightPixels * 0.48f
        if (x <= 0f || y <= 0f) return false

        val tapPath1 = Path().apply { moveTo(x, y) }
        val tapPath2 = Path().apply { moveTo(x, y) }

        val tap1 = GestureDescription.StrokeDescription(tapPath1, 0L, 40L)
        val tap2 = GestureDescription.StrokeDescription(tapPath2, 120L, 40L)

        val gesture = GestureDescription.Builder()
            .addStroke(tap1)
            .addStroke(tap2)
            .build()
        return dispatchGesture(gesture, null, null)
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
            ScrollAction.SCROLL_DOWN -> {
                startY = (screenHeight * 0.5f + swipeLength * 0.5f).coerceAtMost(screenHeight * 0.88f)
                endY = (screenHeight * 0.5f - swipeLength * 0.5f).coerceAtLeast(screenHeight * 0.14f)
            }
            ScrollAction.SCROLL_UP -> {
                startY = (screenHeight * 0.5f - swipeLength * 0.5f).coerceAtLeast(screenHeight * 0.14f)
                endY = (screenHeight * 0.5f + swipeLength * 0.5f).coerceAtMost(screenHeight * 0.88f)
            }
            ScrollAction.DOUBLE_TAP -> return dispatchDoubleTapGesture()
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
