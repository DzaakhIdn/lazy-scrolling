package com.example.vision

import android.os.SystemClock
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.example.data.GestureAxisMode
import com.example.data.GestureDirection
import com.example.data.GestureEvent
import com.example.data.GestureSettings
import com.example.data.MotionTelemetry
import com.example.data.ScrollAction
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sqrt

/**
 * Fully on-device CameraX luminance-delta motion analyzer supporting:
 * 1) Recommended 2-finger focused scroll mode (rejects broad torso/lighting flicker
 *    while tracking compact, crisp up/down finger strokes with lower sensitivity).
 * 2) Air double-tap (two compact bursts in the same spot within 680 ms) mapped to
 *    system-wide DOUBLE_TAP for liking Reels, TikToks, and YouTube Shorts.
 * 3) Anti-Makan mouth-zone suppression and Anti-Bounce return-hand suppression.
 */
class HandMotionAnalyzer(
    private val settingsProvider: () -> GestureSettings,
    private val onTelemetry: (MotionTelemetry) -> Unit,
    private val onGestureDetected: (GestureEvent) -> Unit
) : ImageAnalysis.Analyzer {

    companion object {
        const val GRID_W = 16
        const val GRID_H = 20
        private const val CELL_COUNT = GRID_W * GRID_H
        private const val MAX_TRAIL_AGE_MS = 480L
        private const val MIN_TRAIL_SAMPLES = 3
        private const val DIRECTIONAL_PURITY_THRESHOLD = 0.62f
        private const val MIN_RETURN_GUARD_MS = 1600L

        // Double-tap ("2x ketuk udara") Like detector parameters
        private const val DOUBLE_TAP_MIN_GAP_MS = 140L
        private const val DOUBLE_TAP_MAX_GAP_MS = 720L
        private const val DOUBLE_TAP_MAX_DRIFT = 0.25f
        private const val DOUBLE_TAP_COOLDOWN_MS = 1600L
        private const val BURST_MAX_DURATION_MS = 320L
        private const val BURST_MAX_SWEEP = 0.16f
    }

    private data class TrailSample(
        val x: Float,
        val y: Float,
        val energy: Float,
        val timeMs: Long
    )

    private var prevLumaGrid: FloatArray? = null
    private val currLumaGrid = FloatArray(CELL_COUNT)
    private val energyGrid = FloatArray(CELL_COUNT)
    private val sumGrid = FloatArray(CELL_COUNT)
    private val countGrid = IntArray(CELL_COUNT)

    private val trail = ArrayDeque<TrailSample>()
    private var lastTriggerMs: Long = 0L
    private var lastLikeTriggerMs: Long = 0L
    private var lastTriggeredDirection: GestureDirection? = null
    private var lastCentroidX: Float = 0.5f
    private var lastCentroidY: Float = 0.5f
    private var lastFrameMs: Long = 0L
    private var eventCounter: Long = 0L

    // Burst state machine for air double-tap (Like) detection
    private var inBurst = false
    private var burstStartMs = 0L
    private var burstStartX = 0.5f
    private var burstStartY = 0.5f
    private var burstLastX = 0.5f
    private var burstLastY = 0.5f
    private var burstPeakEnergy = 0f
    private var firstPulseEndMs = 0L
    private var firstPulseX = 0.5f
    private var firstPulseY = 0.5f

    override fun analyze(imageProxy: ImageProxy) {
        try {
            val nowMs = SystemClock.elapsedRealtime()
            val settings = settingsProvider()
            val yPlane = imageProxy.planes.firstOrNull() ?: return
            val buffer = yPlane.buffer
            val rowStride = yPlane.rowStride
            val pixelStride = yPlane.pixelStride
            val width = imageProxy.width
            val height = imageProxy.height
            val rotation = imageProxy.imageInfo.rotationDegrees

            if (width <= 0 || height <= 0) return

            sumGrid.fill(0f)
            countGrid.fill(0)

            val stepX = (width / (GRID_W * 3)).coerceAtLeast(1)
            val stepY = (height / (GRID_H * 3)).coerceAtLeast(1)

            var y = 0
            while (y < height) {
                val rowOffset = y * rowStride
                var x = 0
                while (x < width) {
                    val idx = rowOffset + x * pixelStride
                    if (idx < buffer.limit()) {
                        val luma = (buffer.get(idx).toInt() and 0xFF) / 255f
                        val nx = x.toFloat() / width
                        val ny = y.toFloat() / height

                        val ux: Float
                        val uy: Float
                        when (rotation) {
                            90 -> {
                                ux = ny
                                uy = nx
                            }
                            180 -> {
                                ux = nx
                                uy = 1f - ny
                            }
                            270 -> {
                                ux = 1f - ny
                                uy = 1f - nx
                            }
                            else -> {
                                ux = 1f - nx
                                uy = ny
                            }
                        }

                        val gx = (ux * GRID_W).toInt().coerceIn(0, GRID_W - 1)
                        val gy = (uy * GRID_H).toInt().coerceIn(0, GRID_H - 1)
                        val cell = gy * GRID_W + gx
                        sumGrid[cell] += luma
                        countGrid[cell] += 1
                    }
                    x += stepX
                }
                y += stepY
            }

            for (i in 0 until CELL_COUNT) {
                val c = countGrid[i]
                currLumaGrid[i] = if (c > 0) sumGrid[i] / c else 0f
            }

            val prev = prevLumaGrid
            if (prev == null) {
                prevLumaGrid = currLumaGrid.copyOf()
                lastFrameMs = nowMs
                onTelemetry(MotionTelemetry(isTracking = true))
                return
            }

            // Two-finger precision mode intentionally raises noise floor slightly & tightens
            // cluster compactness so small ambient motion or full-body shifts don't misfire.
            val sensNorm = (settings.sensitivity - 1) / 9f
            val twoFingerBoost = if (settings.twoFingerMode) 0.022f else 0f
            val pixelDiffThreshold = (0.145f - sensNorm * 0.075f) + twoFingerBoost
            val frameEnergyTrigger = (0.030f - sensNorm * 0.015f) + (if (settings.twoFingerMode) 0.008f else 0f)
            val minDisplacement = (0.34f - sensNorm * 0.14f) + (if (settings.twoFingerMode) 0.03f else 0f)

            var weightedX = 0f
            var weightedY = 0f
            var totalWeight = 0f
            var activeCells = 0
            var minGx = GRID_W
            var maxGx = 0
            var sumSqX = 0f

            for (gy in 0 until GRID_H) {
                val cy = (gy + 0.5f) / GRID_H
                for (gx in 0 until GRID_W) {
                    val cx = (gx + 0.5f) / GRID_W
                    val i = gy * GRID_W + gx
                    val diff = abs(currLumaGrid[i] - prev[i])

                    val zoneWeight = if (
                        settings.antiDiningFilter &&
                        cx in 0.30f..0.70f &&
                        cy in 0.46f..0.88f
                    ) {
                        0.36f
                    } else {
                        1.0f
                    }

                    val adjusted = ((diff - pixelDiffThreshold) * zoneWeight).coerceAtLeast(0f)
                    val normalizedEnergy = (adjusted * 4.5f).coerceIn(0f, 1f)
                    energyGrid[i] = normalizedEnergy

                    if (adjusted > 0f) {
                        weightedX += cx * adjusted
                        weightedY += cy * adjusted
                        totalWeight += adjusted
                        activeCells += 1
                        if (gx < minGx) minGx = gx
                        if (gx > maxGx) maxGx = gx
                        sumSqX += cx * cx * adjusted
                    }
                }
            }

            // Smooth frame update to avoid sensor grain flicker
            for (i in 0 until CELL_COUNT) {
                prev[i] = prev[i] * 0.25f + currLumaGrid[i] * 0.75f
            }

            val meanEnergy = (totalWeight / (CELL_COUNT * 0.25f)).coerceIn(0f, 1f)
            val dtSec = ((nowMs - lastFrameMs).coerceAtLeast(16L)) / 1000f
            lastFrameMs = nowMs

            while (trail.isNotEmpty() && nowMs - trail.first().timeMs > MAX_TRAIL_AGE_MS) {
                trail.removeFirst()
            }

            // Reject massive whole-frame lighting flashes or huge torso shifts in 2-finger mode
            val spreadX = if (totalWeight > 0f) {
                val meanX = weightedX / totalWeight
                sqrt((sumSqX / totalWeight - meanX * meanX).coerceAtLeast(0f))
            } else {
                0f
            }
            val clusterCompact = if (settings.twoFingerMode) {
                activeCells in 3..95 && spreadX <= 0.34f
            } else {
                activeCells >= 4
            }

            val hasStrongMotion = totalWeight > 0f && meanEnergy >= frameEnergyTrigger && clusterCompact
            var centroidX = lastCentroidX
            var centroidY = lastCentroidY
            var vx = 0f
            var vy = 0f

            val elapsedSinceTrigger = nowMs - lastTriggerMs
            val cooldownMs = settings.cooldownMs.toLong()
            val cooldownFraction = if (lastTriggerMs == 0L || elapsedSinceTrigger >= cooldownMs) {
                0f
            } else {
                (1f - elapsedSinceTrigger.toFloat() / cooldownMs.toFloat()).coerceIn(0f, 1f)
            }

            if (hasStrongMotion) {
                centroidX = (weightedX / totalWeight).coerceIn(0f, 1f)
                centroidY = (weightedY / totalWeight).coerceIn(0f, 1f)
                vx = (centroidX - lastCentroidX) / dtSec
                vy = (centroidY - lastCentroidY) / dtSec
                lastCentroidX = centroidX
                lastCentroidY = centroidY

                if (cooldownFraction == 0f) {
                    trail.addLast(TrailSample(centroidX, centroidY, meanEnergy, nowMs))
                } else {
                    trail.clear()
                }
            }

            // 1. Evaluate Like (Double-Tap in Air) gesture before clearing trail
            var emitted = false
            if (settings.likeGestureEnabled && cooldownFraction == 0f) {
                val likeCooldownOk = lastLikeTriggerMs == 0L ||
                    (nowMs - lastLikeTriggerMs) >= DOUBLE_TAP_COOLDOWN_MS
                val afterScrollGuardOk = lastTriggerMs == 0L ||
                    elapsedSinceTrigger >= 1100L
                val outsideMouthZone = !(
                    settings.antiDiningFilter &&
                        centroidX in 0.32f..0.68f &&
                        centroidY in 0.48f..0.88f
                    )

                if (updateDoubleTapDetector(hasStrongMotion, centroidX, centroidY, meanEnergy, nowMs) &&
                    likeCooldownOk && afterScrollGuardOk && outsideMouthZone
                ) {
                    lastLikeTriggerMs = nowMs
                    lastTriggerMs = nowMs
                    lastTriggeredDirection = GestureDirection.DOUBLE_TAP
                    trail.clear()
                    resetDoubleTap()
                    eventCounter += 1
                    emitted = true
                    onGestureDetected(
                        GestureEvent(
                            id = eventCounter,
                            direction = GestureDirection.DOUBLE_TAP,
                            action = ScrollAction.DOUBLE_TAP,
                            timestampMs = System.currentTimeMillis(),
                            confidence = 0.88f
                        )
                    )
                }
            } else {
                resetDoubleTap()
            }

            // 2. Evaluate focused 2-finger / swipe scroll trajectory if out of cooldown
            if (!emitted && cooldownFraction == 0f && trail.size >= MIN_TRAIL_SAMPLES) {
                val returnGuardMs = maxOf((cooldownMs * 1.9f).toLong(), MIN_RETURN_GUARD_MS)
                val inReturnGuard = settings.antiBounceGuard &&
                    lastTriggerMs > 0L &&
                    elapsedSinceTrigger < returnGuardMs
                val detected = evaluateTrail(
                    settings = settings,
                    minDisplacement = minDisplacement,
                    sensNorm = sensNorm,
                    inReturnGuard = inReturnGuard
                )
                if (detected != null) {
                    val (direction, confidence) = detected
                    val action = mapDirectionToScrollAction(direction, settings.invertDirection)
                    lastTriggerMs = nowMs
                    lastTriggeredDirection = direction
                    trail.clear()
                    resetDoubleTap()
                    eventCounter += 1
                    onGestureDetected(
                        GestureEvent(
                            id = eventCounter,
                            direction = direction,
                            action = action,
                            timestampMs = System.currentTimeMillis(),
                            confidence = confidence
                        )
                    )
                }
            }

            onTelemetry(
                MotionTelemetry(
                    isTracking = true,
                    hasMotion = hasStrongMotion,
                    centroidX = centroidX,
                    centroidY = centroidY,
                    velocityX = vx,
                    velocityY = vy,
                    energy = meanEnergy,
                    cooldownFraction = cooldownFraction,
                    gridWidth = GRID_W,
                    gridHeight = GRID_H,
                    energyGrid = energyGrid.copyOf(),
                    trailPoints = trail.map { it.x to it.y }
                )
            )
        } finally {
            imageProxy.close()
        }
    }

    /**
     * Detects two crisp, compact hand/finger pulses near the same spot separated by
     * a short pause — mirroring a real double-tap gesture in mid-air to Like a post.
     */
    private fun updateDoubleTapDetector(
        active: Boolean,
        cx: Float,
        cy: Float,
        energy: Float,
        nowMs: Long
    ): Boolean {
        if (firstPulseEndMs > 0L && nowMs - firstPulseEndMs > DOUBLE_TAP_MAX_GAP_MS) {
            firstPulseEndMs = 0L
        }

        if (active) {
            if (!inBurst) {
                inBurst = true
                burstStartMs = nowMs
                burstStartX = cx
                burstStartY = cy
                burstPeakEnergy = energy
            } else {
                burstPeakEnergy = maxOf(burstPeakEnergy, energy)
            }
            burstLastX = cx
            burstLastY = cy
            return false
        }

        // Motion just settled — check if the completed burst qualifies as a compact tap pulse
        if (inBurst) {
            inBurst = false
            val durationMs = nowMs - burstStartMs
            val sweep = hypot(burstLastX - burstStartX, burstLastY - burstStartY)
            val isCompactPulse = durationMs in 40L..BURST_MAX_DURATION_MS &&
                sweep <= BURST_MAX_SWEEP &&
                burstPeakEnergy >= 0.045f

            if (isCompactPulse) {
                if (firstPulseEndMs == 0L) {
                    firstPulseEndMs = nowMs
                    firstPulseX = (burstStartX + burstLastX) * 0.5f
                    firstPulseY = (burstStartY + burstLastY) * 0.5f
                } else {
                    val gapMs = burstStartMs - firstPulseEndMs
                    val pulseMidX = (burstStartX + burstLastX) * 0.5f
                    val pulseMidY = (burstStartY + burstLastY) * 0.5f
                    val drift = hypot(pulseMidX - firstPulseX, pulseMidY - firstPulseY)
                    if (gapMs in DOUBLE_TAP_MIN_GAP_MS..DOUBLE_TAP_MAX_GAP_MS && drift <= DOUBLE_TAP_MAX_DRIFT) {
                        return true
                    } else {
                        // Treat this tap as the new first pulse
                        firstPulseEndMs = nowMs
                        firstPulseX = pulseMidX
                        firstPulseY = pulseMidY
                    }
                }
            }
        }
        return false
    }

    private fun resetDoubleTap() {
        inBurst = false
        firstPulseEndMs = 0L
        burstPeakEnergy = 0f
    }

    fun reset() {
        prevLumaGrid = null
        trail.clear()
        lastTriggerMs = 0L
        lastLikeTriggerMs = 0L
        lastTriggeredDirection = null
        resetDoubleTap()
    }

    private fun evaluateTrail(
        settings: GestureSettings,
        minDisplacement: Float,
        sensNorm: Float,
        inReturnGuard: Boolean
    ): Pair<GestureDirection, Float>? {
        val start = trail.first()
        val end = trail.last()
        val dx = end.x - start.x
        val dy = end.y - start.y
        val netDist = hypot(dx, dy)
        val durationSec = ((end.timeMs - start.timeMs).coerceAtLeast(32L)) / 1000f
        val speed = netDist / durationSec

        val minSpeed = (0.90f - sensNorm * 0.34f) + (if (settings.twoFingerMode) 0.10f else 0f)
        if (netDist < minDisplacement || speed < minSpeed) return null

        var pathLength = 0f
        var prevSample: TrailSample? = null
        for (sample in trail) {
            if (prevSample != null) {
                pathLength += hypot(sample.x - prevSample.x, sample.y - prevSample.y)
            }
            prevSample = sample
        }
        val purity = if (pathLength > 0.001f) (netDist / pathLength).coerceIn(0f, 1f) else 0f
        if (purity < DIRECTIONAL_PURITY_THRESHOLD) return null

        val isHorizontalDominant = abs(dx) > abs(dy) * 1.2f
        val isVerticalDominant = abs(dy) > abs(dx) * 1.2f

        val candidate = when (settings.axisMode) {
            GestureAxisMode.HORIZONTAL -> when {
                isHorizontalDominant && dx < 0f -> GestureDirection.LEFT
                isHorizontalDominant && dx > 0f -> GestureDirection.RIGHT
                else -> null
            }
            GestureAxisMode.VERTICAL -> when {
                isVerticalDominant && dy < 0f -> GestureDirection.UP
                isVerticalDominant && dy > 0f -> GestureDirection.DOWN
                else -> null
            }
            GestureAxisMode.BOTH -> when {
                isHorizontalDominant -> if (dx < 0f) GestureDirection.LEFT else GestureDirection.RIGHT
                isVerticalDominant -> if (dy < 0f) GestureDirection.UP else GestureDirection.DOWN
                else -> null
            }
        } ?: return null

        val lastDir = lastTriggeredDirection
        if (inReturnGuard && lastDir != null && lastDir != GestureDirection.DOUBLE_TAP &&
            candidate == oppositeOf(lastDir)
        ) {
            if (speed < minSpeed * 1.65f || netDist < minDisplacement * 1.28f) {
                return null
            }
        }

        val confidence = ((netDist / (minDisplacement * 1.6f)) * 0.55f + purity * 0.45f)
            .coerceIn(0.6f, 0.99f)
        return candidate to confidence
    }

    private fun oppositeOf(direction: GestureDirection): GestureDirection = when (direction) {
        GestureDirection.UP -> GestureDirection.DOWN
        GestureDirection.DOWN -> GestureDirection.UP
        GestureDirection.LEFT -> GestureDirection.RIGHT
        GestureDirection.RIGHT -> GestureDirection.LEFT
        GestureDirection.DOUBLE_TAP -> GestureDirection.DOUBLE_TAP
    }

    private fun mapDirectionToScrollAction(
        direction: GestureDirection,
        invert: Boolean
    ): ScrollAction {
        val naturalAction = when (direction) {
            GestureDirection.UP, GestureDirection.LEFT -> ScrollAction.SCROLL_DOWN
            GestureDirection.DOWN, GestureDirection.RIGHT -> ScrollAction.SCROLL_UP
            GestureDirection.DOUBLE_TAP -> ScrollAction.DOUBLE_TAP
        }
        if (naturalAction == ScrollAction.DOUBLE_TAP) return ScrollAction.DOUBLE_TAP
        return if (!invert) {
            naturalAction
        } else {
            if (naturalAction == ScrollAction.SCROLL_DOWN) ScrollAction.SCROLL_UP else ScrollAction.SCROLL_DOWN
        }
    }
}
