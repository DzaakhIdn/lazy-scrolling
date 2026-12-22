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

/**
 * Lightweight, fully on-device CameraX luminance-delta motion analyzer.
 * Computes a downsampled 16x20 energy grid directly from the Y plane, applies
 * an optional lower-center "Anti-Makan" face/mouth jitter suppression mask,
 * tracks weighted hand-motion centroids over a short swipe window, and emits
 * debounced directional scroll gestures.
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
        private const val DIRECTIONAL_PURITY_THRESHOLD = 0.58f
        private const val MIN_RETURN_GUARD_MS = 1600L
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
    private var lastTriggeredDirection: GestureDirection? = null
    private var lastCentroidX: Float = 0.5f
    private var lastCentroidY: Float = 0.5f
    private var lastFrameMs: Long = 0L
    private var eventCounter: Long = 0L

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

            // Sample sparsely for ultra-fast, low-power analysis at 30+ fps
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

                        // Rotate & horizontally mirror for natural front-camera user view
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

            // Sensitivity 1..10 maps to lower delta threshold and easier swipe trigger
            val sensNorm = (settings.sensitivity - 1) / 9f
            val pixelDiffThreshold = 0.14f - sensNorm * 0.085f // 0.14 -> 0.055
            val frameEnergyTrigger = 0.032f - sensNorm * 0.017f // 0.032 -> 0.015
            val minDisplacement = 0.34f - sensNorm * 0.17f // 0.34 -> 0.17

            var weightedX = 0f
            var weightedY = 0f
            var totalWeight = 0f
            var activeCells = 0

            for (gy in 0 until GRID_H) {
                val cy = (gy + 0.5f) / GRID_H
                for (gx in 0 until GRID_W) {
                    val cx = (gx + 0.5f) / GRID_W
                    val i = gy * GRID_W + gx
                    val diff = abs(currLumaGrid[i] - prev[i])

                    // Anti-Makan filter dampens subtle central-lower mouth/chewing motion
                    val zoneWeight = if (
                        settings.antiDiningFilter &&
                        cx in 0.30f..0.70f &&
                        cy in 0.46f..0.88f
                    ) {
                        0.38f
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
                    }
                }
            }

            // Blend previous frame slightly to suppress sensor flicker
            for (i in 0 until CELL_COUNT) {
                prev[i] = prev[i] * 0.25f + currLumaGrid[i] * 0.75f
            }

            val meanEnergy = (totalWeight / (CELL_COUNT * 0.25f)).coerceIn(0f, 1f)
            val dtSec = ((nowMs - lastFrameMs).coerceAtLeast(16L)) / 1000f
            lastFrameMs = nowMs

            // Prune stale trail samples
            while (trail.isNotEmpty() && nowMs - trail.first().timeMs > MAX_TRAIL_AGE_MS) {
                trail.removeFirst()
            }

            val hasStrongMotion = totalWeight > 0f && meanEnergy >= frameEnergyTrigger && activeCells >= 4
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
                // Never record trail samples during cooldown so lowering your hand right after
                // a swipe cannot queue up an instant reverse scroll when cooldown expires.
                if (cooldownFraction == 0f) {
                    trail.addLast(TrailSample(centroidX, centroidY, meanEnergy, nowMs))
                } else {
                    trail.clear()
                }
            }

            // Evaluate swipe trajectory if out of cooldown
            if (cooldownFraction == 0f && trail.size >= MIN_TRAIL_SAMPLES) {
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

    fun reset() {
        prevLumaGrid = null
        trail.clear()
        lastTriggerMs = 0L
        lastTriggeredDirection = null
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

        // Require a brisk, intentional flick rather than a slow hand drop back to rest
        val minSpeed = 0.85f - sensNorm * 0.35f // 0.85 -> 0.50 screen-heights/sec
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

        val isHorizontalDominant = abs(dx) > abs(dy) * 1.15f
        val isVerticalDominant = abs(dy) > abs(dx) * 1.15f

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

        // Suppress accidental reverse gesture while returning hand back to rest position
        // unless the user makes a noticeably faster, longer deliberate opposite swipe.
        val lastDir = lastTriggeredDirection
        if (inReturnGuard && lastDir != null && candidate == oppositeOf(lastDir)) {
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
    }

    private fun mapDirectionToScrollAction(
        direction: GestureDirection,
        invert: Boolean
    ): ScrollAction {
        val naturalAction = when (direction) {
            GestureDirection.UP, GestureDirection.LEFT -> ScrollAction.SCROLL_DOWN
            GestureDirection.DOWN, GestureDirection.RIGHT -> ScrollAction.SCROLL_UP
        }
        return if (!invert) {
            naturalAction
        } else {
            if (naturalAction == ScrollAction.SCROLL_DOWN) ScrollAction.SCROLL_UP else ScrollAction.SCROLL_DOWN
        }
    }
}
