package com.example.data

enum class GestureAxisMode(val label: String, val desc: String) {
    VERTICAL("Atas / Bawah", "Kibas vertikal seperti menyapu layar"),
    HORIZONTAL("Kiri / Kanan", "Cocok saat sendok berada di depan wajah"),
    BOTH("Semua Arah", "Deteksi vertikal & horizontal sekaligus")
}

enum class ScrollDistance(val label: String, val screenFraction: Float) {
    SHORT("Pendek", 0.34f),
    MEDIUM("Standar", 0.56f),
    LONG("Penuh", 0.78f)
}

enum class GesturePreset(val label: String) {
    DINING("Mode Makan"),
    REELS("Reels & TikTok"),
    READING("Baca Artikel"),
    CUSTOM("Kustom")
}

enum class GestureDirection(val label: String, val shortArrow: String) {
    UP("Kibas Atas", "↑"),
    DOWN("Kibas Bawah", "↓"),
    LEFT("Kibas Kiri", "←"),
    RIGHT("Kibas Kanan", "→")
}

enum class ScrollAction(val label: String) {
    SCROLL_DOWN("Scroll Bawah"),
    SCROLL_UP("Scroll Atas")
}

data class GestureSettings(
    val axisMode: GestureAxisMode = GestureAxisMode.HORIZONTAL,
    val invertDirection: Boolean = false,
    val sensitivity: Int = 6, // 1..10
    val scrollDistance: ScrollDistance = ScrollDistance.MEDIUM,
    val cooldownMs: Int = 900, // 400..1800
    val antiDiningFilter: Boolean = true,
    val antiBounceGuard: Boolean = true,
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
        result = 31 * result + energyGrid.contentHashCode()
        return result
    }
}
