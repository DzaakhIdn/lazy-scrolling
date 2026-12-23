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
 * 1) Symmetric 2-finger / hand vertical scroll mode using active-area energy normalization
 *    and squared-weight centroid focus so both left and right hands respond equally well
 *    while still rejecting broad torso shifts and whole-frame lighting flicker.
 * 2) Responsive air double-tap ("2x ketuk udara") mapped to system-wide DOUBLE_TAP for
 *    liking Reels, TikToks, and YouTube Shorts.
 * 3) Focused Anti-Makan mouth-zone suppression and Anti-Bounce return-hand suppression.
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

        // Tightened bottom-center Anti-Makan mouth/chin zone (shared with MotionRadarOverlay)
        const val MOUTH_MIN_X = 0.40f
        const val MOUTH_MAX_X = 0.60f
        const val MOUTH_MIN_Y = 0.62f
        const val MOUTH_MAX_Y = 0.88f
        private const val MOUTH_ZONE_WEIGHT = 0.50f

        // Normalize energy by a realistic 2-finger/hand cluster (~24 of 320 cells)
        // instead of 80 cells so compact finger movements never get diluted out.
        private const val ACTIVE_AREA_NORM = 24f

        private const val MAX_TRAIL_AGE_MS = 460L
        private const val MIN_TRAIL_SAMPLES = 3
        private const val DIRECTIONAL_PURITY_THRESHOLD = 0.58f
        private const val AXIS_DOMINANCE_RATIO = 1.15f
        private const val MIN_RETURN_GUARD_MS = 2200L

        // Double-tap ("2x ketuk udara") Like detector parameters — intentionally strict
        // so single waves, pauses, and upward scroll flicks never falsely trigger Like.
        private const val DOUBLE_TAP_MIN_GAP_MS = 110L
        private const val DOUBLE_TAP_MAX_GAP_MS = 680L
        private const val DOUBLE_TAP_MAX_DRIFT = 0.20f
        private const val DOUBLE_TAP_COOLDOWN_MS = 1600L
        private const val AFTER_SCROLL_LIKE_GUARD_MS = 1000L
        private const val BURST_MIN_DURATION_MS = 35L
        private const val BURST_MAX_DURATION_MS = 280L
        private const val BURST_MAX_SWEEP = 0.14f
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
    private var burstPeakCell = 0f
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

            val sensNorm = ((settings.sensitivity - 1) / 9f).coerceIn(0f, 1f)
            // Keep pixelDiffThreshold balanced across both modes; twoFingerMode filters by
            // cluster compactness (rejecting whole-body shifts & lighting flashes) instead of
            // penalizing small finger sensitivity.
            val pixelDiffThreshold = 0.115f - sensNorm * 0.052f
            val frameEnergyTrigger = 0.034f - sensNorm * 0.016f
            val tapPeakTrigger = 0.095f - sensNorm * 0.032f
            val minDisplacement = 0.28f - sensNorm * 0.10f

            var totalWeight = 0f
            var focusWeightedX = 0f
            var focusWeightedY = 0f
            var focusWeightSum = 0f
            var focusSumSqX = 0f
            var peakCellExcess = 0f
            var activeCells = 0

            for (gy in 0 until GRID_H) {
                val cy = (gy + 0.5f) / GRID_H
                for (gx in 0 until GRID_W) {
                    val cx = (gx + 0.5f) / GRID_W
                    val i = gy * GRID_W + gx
                    val diff = abs(currLumaGrid[i] - prev[i])

                    val zoneWeight = if (
                        settings.antiDiningFilter &&
                        cx in MOUTH_MIN_X..MOUTH_MAX_X &&
                        cy in MOUTH_MIN_Y..MOUTH_MAX_Y
                    ) {
                        MOUTH_ZONE_WEIGHT
                    } else {
                        1.0f
                    }

                    val adjusted = ((diff - pixelDiffThreshold) * zoneWeight).coerceAtLeast(0f)
                    energyGrid[i] = (adjusted * 5.2f).coerceIn(0f, 1f)

                    if (adjusted > 0f) {
                        totalWeight += adjusted
                        activeCells += 1
                        if (adjusted > peakCellExcess) peakCellExcess = adjusted
                        // Squared weighting focuses centroid/spread tightly on the dominant hand
                        // cluster so faint opposite-side noise cannot pull tracking off center.
                        val focusW = adjusted * adjusted
                        focusWeightedX += cx * focusW
                        focusWeightedY += cy * focusW
                        focusWeightSum += focusW
                        focusSumSqX += cx * cx * focusW
                    }
                }
            }

            // Slightly gentler blend (0.35 / 0.65) preserves moving finger contrast cleanly
            // across dim indoor lighting and slower front-camera frame rates.
            for (i in 0 until CELL_COUNT) {
                prev[i] = prev[i] * 0.35f + currLumaGrid[i] * 0.65f
            }

            val clusterEnergy = (totalWeight / ACTIVE_AREA_NORM).coerceIn(0f, 1f)
            val dtSec = ((nowMs - lastFrameMs).coerceAtLeast(16L)) / 1000f
            lastFrameMs = nowMs

            while (trail.isNotEmpty() && nowMs - trail.first().timeMs > MAX_TRAIL_AGE_MS) {
                trail.removeFirst()
            }

            val spreadX = if (focusWeightSum > 0f) {
                val meanX = focusWeightedX / focusWeightSum
                sqrt((focusSumSqX / focusWeightSum - meanX * meanX).coerceAtLeast(0f))
            } else {
                0f
            }

            val clusterCompact = if (settings.twoFingerMode) {
                activeCells in 2..110 && spreadX <= 0.42f
            } else {
                activeCells in 2..165
            }

            val hasStrongMotion = focusWeightSum > 0f &&
                clusterCompact &&
                clusterEnergy >= frameEnergyTrigger

            val hasTapMotion = focusWeightSum > 0f &&
                activeCells in 3..65 &&
                spreadX <= 0.30f &&
                clusterEnergy >= frameEnergyTrigger * 1.05f &&
                peakCellExcess >= tapPeakTrigger

            var centroidX = lastCentroidX
            var centroidY = lastCentroidY
            var vx = 0f
            var vy = 0f

            val motionX = if (focusWeightSum > 0f) (focusWeightedX / focusWeightSum).coerceIn(0f, 1f) else lastCentroidX
            val motionY = if (focusWeightSum > 0f) (focusWeightedY / focusWeightSum).coerceIn(0f, 1f) else lastCentroidY

            val elapsedSinceTrigger = nowMs - lastTriggerMs
            val cooldownMs = settings.cooldownMs.toLong()
            val cooldownFraction = if (lastTriggerMs == 0L || elapsedSinceTrigger >= cooldownMs) {
                0f
            } else {
                (1f - elapsedSinceTrigger.toFloat() / cooldownMs.toFloat()).coerceIn(0f, 1f)
            }

            if (hasStrongMotion) {
                centroidX = motionX
                centroidY = motionY
                vx = (centroidX - lastCentroidX) / dtSec
                vy = (centroidY - lastCentroidY) / dtSec
                lastCentroidX = centroidX
                lastCentroidY = centroidY

                if (cooldownFraction == 0f) {
                    trail.addLast(TrailSample(centroidX, centroidY, clusterEnergy, nowMs))
                } else {
                    trail.clear()
                }
            }

            // 1. Evaluate scroll trajectory FIRST so crisp upward/downward flicks always win
            //    and never get hijacked or locked out by the double-tap Like detector.
            var emitted = false
            if (cooldownFraction == 0f && trail.size >= MIN_TRAIL_SAMPLES) {
                val returnGuardMs = maxOf((cooldownMs * 2.3f).toLong(), MIN_RETURN_GUARD_MS)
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
                    emitted = true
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

            // 2. Evaluate Like (Air Double-Tap) only when not actively scrolling
            val trailIsWideSwipe = trail.size >= 2 &&
                hypot(trail.last().x - trail.first().x, trail.last().y - trail.first().y) > 0.16f
            if (!emitted && settings.likeGestureEnabled && cooldownFraction == 0f) {
                if (trailIsWideSwipe) {
                    resetDoubleTap()
                } else {
                    val likeCooldownOk = lastLikeTriggerMs == 0L ||
                        (nowMs - lastLikeTriggerMs) >= DOUBLE_TAP_COOLDOWN_MS
                    val afterScrollGuardOk = lastTriggerMs == 0L ||
                        elapsedSinceTrigger >= AFTER_SCROLL_LIKE_GUARD_MS

                    val doubleTapDetected = updateDoubleTapDetector(
                        active = hasTapMotion,
                        cx = motionX,
                        cy = motionY,
                        clusterEnergy = clusterEnergy,
                        peakCell = peakCellExcess,
                        energyFloor = frameEnergyTrigger * 1.10f,
                        peakFloor = tapPeakTrigger * 1.12f,
                        antiDiningFilter = settings.antiDiningFilter,
                        nowMs = nowMs
                    )

                    if (doubleTapDetected && likeCooldownOk && afterScrollGuardOk) {
                        lastLikeTriggerMs = nowMs
                        lastTriggerMs = nowMs
                        lastTriggeredDirection = GestureDirection.DOUBLE_TAP
                        trail.clear()
                        resetDoubleTap()
                        eventCounter += 1
                        onGestureDetected(
                            GestureEvent(
                                id = eventCounter,
                                direction = GestureDirection.DOUBLE_TAP,
                                action = ScrollAction.DOUBLE_TAP,
                                timestampMs = System.currentTimeMillis(),
                                confidence = 0.90f
                            )
                        )
                    }
                }
            } else {
                resetDoubleTap()
            }

            val likeTapPending = firstPulseEndMs > 0L && (nowMs - firstPulseEndMs) <= DOUBLE_TAP_MAX_GAP_MS

            onTelemetry(
                MotionTelemetry(
                    isTracking = true,
                    hasMotion = hasStrongMotion,
                    centroidX = centroidX,
                    centroidY = centroidY,
                    velocityX = vx,
                    velocityY = vy,
                    energy = clusterEnergy,
                    cooldownFraction = cooldownFraction,
                    likeTapPending = likeTapPending,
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
     * a short pause (or sharp energy valley) — mirroring a real double-tap in mid-air.
     */
    private fun updateDoubleTapDetector(
        active: Boolean,
        cx: Float,
        cy: Float,
        clusterEnergy: Float,
        peakCell: Float,
        energyFloor: Float,
        peakFloor: Float,
        antiDiningFilter: Boolean,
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
                burstPeakEnergy = clusterEnergy
                burstPeakCell = peakCell
            } else {
                burstPeakEnergy = maxOf(burstPeakEnergy, clusterEnergy)
                burstPeakCell = maxOf(burstPeakCell, peakCell)
            }
            burstLastX = cx
            burstLastY = cy
            return false
        }

        if (inBurst) {
            inBurst = false
            val durationMs = nowMs - burstStartMs
            val sweep = hypot(burstLastX - burstStartX, burstLastY - burstStartY)
            val pulseMidX = (burstStartX + burstLastX) * 0.5f
            val pulseMidY = (burstStartY + burstLastY) * 0.5f
            val outsideMouthZone = !(
                antiDiningFilter &&
                    pulseMidX in MOUTH_MIN_X..MOUTH_MAX_X &&
                    pulseMidY in MOUTH_MIN_Y..MOUTH_MAX_Y
                )
            // Require BOTH strong cluster energy AND strong peak cell to ignore subtle noise
            val strongEnough = burstPeakEnergy >= energyFloor && burstPeakCell >= peakFloor
            val isCompactPulse = outsideMouthZone &&
                strongEnough &&
                durationMs in BURST_MIN_DURATION_MS..BURST_MAX_DURATION_MS &&
                sweep <= BURST_MAX_SWEEP

            if (isCompactPulse) {
                if (firstPulseEndMs == 0L) {
                    firstPulseEndMs = nowMs
                    firstPulseX = pulseMidX
                    firstPulseY = pulseMidY
                } else {
                    val gapMs = burstStartMs - firstPulseEndMs
                    val drift = hypot(pulseMidX - firstPulseX, pulseMidY - firstPulseY)
                    if (gapMs in DOUBLE_TAP_MIN_GAP_MS..DOUBLE_TAP_MAX_GAP_MS && drift <= DOUBLE_TAP_MAX_DRIFT) {
                        return true
                    } else if (gapMs > DOUBLE_TAP_MAX_GAP_MS || drift > DOUBLE_TAP_MAX_DRIFT) {
                        // Start fresh from this crisp tap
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
        burstPeakCell = 0f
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
        val fullResult = evaluateSegment(
            startIdx = 0,
            settings = settings,
            minDisplacement = minDisplacement,
            sensNorm = sensNorm,
            inReturnGuard = inReturnGuard,
            speedMultiplier = 1.0f
        )
        if (fullResult != null) return fullResult

        // Check the recent ~240ms sub-window only for clearly crisp flicks so slow
        // prep lifts or hand returns don't falsely trigger on a tiny fast ending segment.
        val endTime = trail.last().timeMs
        val recentStartIdx = trail.indexOfFirst { endTime - it.timeMs <= 240L }
        if (recentStartIdx > 0 && trail.size - recentStartIdx >= MIN_TRAIL_SAMPLES) {
            return evaluateSegment(
                startIdx = recentStartIdx,
                settings = settings,
                minDisplacement = minDisplacement,
                sensNorm = sensNorm,
                inReturnGuard = inReturnGuard,
                speedMultiplier = 1.25f
            )
        }
        return null
    }

    private fun evaluateSegment(
        startIdx: Int,
        settings: GestureSettings,
        minDisplacement: Float,
        sensNorm: Float,
        inReturnGuard: Boolean,
        speedMultiplier: Float
    ): Pair<GestureDirection, Float>? {
        val start = trail[startIdx]
        val end = trail.last()
        val dx = end.x - start.x
        val dy = end.y - start.y
        val netDist = hypot(dx, dy)
        val durationSec = ((end.timeMs - start.timeMs).coerceAtLeast(32L)) / 1000f
        val speed = netDist / durationSec

        val minSpeed = (0.80f - sensNorm * 0.26f) * speedMultiplier
        if (netDist < minDisplacement || speed < minSpeed) return null

        var pathLength = 0f
        var prevSample: TrailSample? = null
        for (i in startIdx until trail.size) {
            val sample = trail[i]
            if (prevSample != null) {
                pathLength += hypot(sample.x - prevSample.x, sample.y - prevSample.y)
            }
            prevSample = sample
        }
        val purity = if (pathLength > 0.001f) (netDist / pathLength).coerceIn(0f, 1f) else 0f
        if (purity < DIRECTIONAL_PURITY_THRESHOLD) return null

        val isHorizontalDominant = abs(dx) > abs(dy) * AXIS_DOMINANCE_RATIO
        val isVerticalDominant = abs(dy) > abs(dx) * AXIS_DOMINANCE_RATIO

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
            // Strongly ignore normal gravity-assisted hand drops/returns right after a scroll;
            // only allow an immediate opposite scroll if it's unmistakably fast and wide.
            if (speed < minSpeed * 1.95f || netDist < minDisplacement * 1.38f) {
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
