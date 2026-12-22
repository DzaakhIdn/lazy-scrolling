package com.example.data

import androidx.annotation.StringRes
import com.example.R

enum class GestureAxisMode(
    @StringRes val labelRes: Int,
    @StringRes val shortLabelRes: Int,
    @StringRes val descRes: Int
) {
    VERTICAL(R.string.axis_vertical, R.string.axis_vertical_short, R.string.axis_vertical_desc),
    HORIZONTAL(R.string.axis_horizontal, R.string.axis_horizontal_short, R.string.axis_horizontal_desc),
    BOTH(R.string.axis_both, R.string.axis_both_short, R.string.axis_both_desc)
}

enum class ScrollDistance(@StringRes val labelRes: Int, val screenFraction: Float) {
    SHORT(R.string.dist_short, 0.34f),
    MEDIUM(R.string.dist_medium, 0.56f),
    LONG(R.string.dist_long, 0.78f)
}

enum class GesturePreset(@StringRes val labelRes: Int) {
    DINING(R.string.preset_dining),
    REELS(R.string.preset_reels),
    READING(R.string.preset_reading),
    CUSTOM(R.string.preset_custom)
}

enum class GestureDirection(
    @StringRes val labelRes: Int,
    @StringRes val shortWordRes: Int,
    val shortArrow: String
) {
    UP(R.string.gesture_up, R.string.gesture_word_up, "↑"),
    DOWN(R.string.gesture_down, R.string.gesture_word_down, "↓"),
    LEFT(R.string.gesture_left, R.string.gesture_word_left, "←"),
    RIGHT(R.string.gesture_right, R.string.gesture_word_right, "→"),
    DOUBLE_TAP(R.string.gesture_double_tap, R.string.gesture_word_like, "♥")
}

enum class ScrollAction(@StringRes val labelRes: Int) {
    SCROLL_DOWN(R.string.action_scroll_down),
    SCROLL_UP(R.string.action_scroll_up),
    DOUBLE_TAP(R.string.action_double_tap)
}

data class GestureSettings(
    val axisMode: GestureAxisMode = GestureAxisMode.VERTICAL,
    val twoFingerMode: Boolean = true,
    val likeGestureEnabled: Boolean = true,
    val invertDirection: Boolean = false,
    val sensitivity: Int = 6, // 1..10 (balanced default for 2-finger scroll & air double-tap)
    val scrollDistance: ScrollDistance = ScrollDistance.MEDIUM,
    val cooldownMs: Int = 950, // 400..1800
    val antiDiningFilter: Boolean = true,
    val antiBounceGuard: Boolean = true,
    val onlyScrollApps: Boolean = true,
    val enabledAppGroups: Set<ScrollAppGroup> = ScrollAppGroup.DEFAULT_GROUPS,
    val hapticFeedback: Boolean = true,
    val soundFeedback: Boolean = false,
    val activePreset: GesturePreset = GesturePreset.DINING,
    val totalScrollCount: Int = 0
)

data class GestureEvent(
    val id: Long,
    val direction: GestureDirection,
    val action: ScrollAction,
    val timestampMs: Long,
    val confidence: Float
)

data class MotionTelemetry(
    val isTracking: Boolean = false,
    val hasMotion: Boolean = false,
    val centroidX: Float = 0.5f,
    val centroidY: Float = 0.5f,
    val velocityX: Float = 0f,
    val velocityY: Float = 0f,
    val energy: Float = 0f,
    val cooldownFraction: Float = 0f, // 1f = just triggered, 0f = ready
    val likeTapPending: Boolean = false, // true after tap 1 of 2 is detected
    val gridWidth: Int = 16,
    val gridHeight: Int = 20,
    val energyGrid: FloatArray = FloatArray(16 * 20),
    val trailPoints: List<Pair<Float, Float>> = emptyList()
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MotionTelemetry) return false
        return isTracking == other.isTracking &&
            hasMotion == other.hasMotion &&
            centroidX == other.centroidX &&
            centroidY == other.centroidY &&
            velocityX == other.velocityX &&
            velocityY == other.velocityY &&
            energy == other.energy &&
            cooldownFraction == other.cooldownFraction &&
            likeTapPending == other.likeTapPending &&
            trailPoints == other.trailPoints &&
            energyGrid.contentEquals(other.energyGrid)
    }

    override fun hashCode(): Int {
        var result = isTracking.hashCode()
        result = 31 * result + hasMotion.hashCode()
        result = 31 * result + centroidX.hashCode()
        result = 31 * result + centroidY.hashCode()
        result = 31 * result + energy.hashCode()
        result = 31 * result + cooldownFraction.hashCode()
        result = 31 * result + likeTapPending.hashCode()
        result = 31 * result + energyGrid.contentHashCode()
        return result
    }
}
