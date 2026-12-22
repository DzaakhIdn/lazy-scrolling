package com.example.ui.components

import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.GestureEvent
import com.example.data.GestureSettings
import com.example.data.MotionTelemetry
import com.example.vision.HandMotionAnalyzer
import java.util.concurrent.Executors

/**
 * Draws the real-time 16x20 motion energy dots, optional Anti-Makan damped safe-zone,
 * smoothed swipe trajectory trail, active hand centroid ring, and cooldown indicator.
 */
@Composable
fun MotionRadarOverlay(
    telemetry: MotionTelemetry,
    antiDiningFilter: Boolean,
    modifier: Modifier = Modifier
) {
    val sensorColor = MaterialTheme.colorScheme.secondary
    val accentColor = MaterialTheme.colorScheme.primary
    val safeZoneColor = MaterialTheme.colorScheme.tertiary

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Optional Anti-Makan lower-center mouth/chin zone guide (synced with analyzer)
        if (antiDiningFilter) {
            val zx = w * HandMotionAnalyzer.MOUTH_MIN_X
            val zy = h * HandMotionAnalyzer.MOUTH_MIN_Y
            val zw = w * (HandMotionAnalyzer.MOUTH_MAX_X - HandMotionAnalyzer.MOUTH_MIN_X)
            val zh = h * (HandMotionAnalyzer.MOUTH_MAX_Y - HandMotionAnalyzer.MOUTH_MIN_Y)
            drawRoundRect(
                color = safeZoneColor.copy(alpha = 0.08f),
                topLeft = Offset(zx, zy),
                size = Size(zw, zh),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
            )
            drawRoundRect(
                color = safeZoneColor.copy(alpha = 0.42f),
                topLeft = Offset(zx, zy),
                size = Size(zw, zh),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                style = Stroke(width = 1.2.dp.toPx())
            )
        }

        // Motion energy heatmap dots
        val gw = telemetry.gridWidth
        val gh = telemetry.gridHeight
        val cellW = w / gw
        val cellH = h / gh
        val grid = telemetry.energyGrid

        if (grid.size >= gw * gh) {
            for (gy in 0 until gh) {
                for (gx in 0 until gw) {
                    val energy = grid[gy * gw + gx]
                    if (energy > 0.14f) {
                        val center = Offset((gx + 0.5f) * cellW, (gy + 0.5f) * cellH)
                        val radius = (2.dp.toPx() + energy * 4.5.dp.toPx())
                        val dotColor = if (energy > 0.55f) accentColor else sensorColor
                        drawCircle(
                            color = dotColor.copy(alpha = (energy * 0.72f).coerceIn(0.15f, 0.78f)),
                            radius = radius,
                            center = center
                        )
                    }
                }
            }
        }

        // Swipe motion trail
        val trail = telemetry.trailPoints
        if (trail.size >= 2) {
            val path = Path()
            trail.forEachIndexed { index, (tx, ty) ->
                val p = Offset(tx * w, ty * h)
                if (index == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }
            drawPath(
                path = path,
                color = accentColor.copy(alpha = 0.85f),
                style = Stroke(
                    width = 3.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }

        // Active hand centroid tracker ring
        if (telemetry.hasMotion) {
            val c = Offset(telemetry.centroidX * w, telemetry.centroidY * h)
            drawCircle(
                color = accentColor.copy(alpha = 0.25f),
                radius = 18.dp.toPx(),
                center = c
            )
            drawCircle(
                color = sensorColor,
                radius = 9.dp.toPx(),
                center = c,
                style = Stroke(width = 2.5.dp.toPx())
            )
            drawCircle(
                color = Color.White,
                radius = 3.dp.toPx(),
                center = c
            )
        }

        // Subtle coral indicator in top-right when tap 1 of 2 (Like) is waiting for tap 2
        if (telemetry.likeTapPending) {
            val likeColor = Color(0xFFE53955)
            val indicatorCenter = Offset(w - 14.dp.toPx(), 14.dp.toPx())
            drawCircle(
                color = likeColor.copy(alpha = 0.28f),
                radius = 10.dp.toPx(),
                center = indicatorCenter
            )
            drawCircle(
                color = likeColor,
                radius = 5.dp.toPx(),
                center = indicatorCenter
            )
        }

        // Cooldown sweep bar along bottom edge
        if (telemetry.cooldownFraction > 0f) {
            val barH = 4.dp.toPx()
            drawRect(
                color = accentColor.copy(alpha = 0.9f),
                topLeft = Offset(0f, h - barH),
                size = Size(w * telemetry.cooldownFraction, barH)
            )
        }
    }
}

/**
 * Live front-camera PreviewView paired with HandMotionAnalyzer for the in-app Testing Lab.
 * Only binds hardware camera when active and not superseded by the foreground service.
 */
@Composable
fun CameraRadarPreview(
    enabled: Boolean,
    settingsProvider: () -> GestureSettings,
    onTelemetry: (MotionTelemetry) -> Unit,
    onGestureDetected: (GestureEvent) -> Unit,
    telemetry: MotionTelemetry,
    antiDiningFilter: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
    val latestSettingsProvider by androidx.compose.runtime.rememberUpdatedState(settingsProvider)
    val latestOnTelemetry by androidx.compose.runtime.rememberUpdatedState(onTelemetry)
    val latestOnGesture by androidx.compose.runtime.rememberUpdatedState(onGestureDetected)
    var cameraError by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        if (enabled && !cameraError) {
            val previewView = remember {
                PreviewView(context).apply {
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
            }
            val executor = remember { Executors.newSingleThreadExecutor() }

            DisposableEffect(lifecycleOwner, enabled) {
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                var providerRef: ProcessCameraProvider? = null
                val analyzer = HandMotionAnalyzer(
                    settingsProvider = { latestSettingsProvider() },
                    onTelemetry = { t -> mainExecutor.execute { latestOnTelemetry(t) } },
                    onGestureDetected = { e -> mainExecutor.execute { latestOnGesture(e) } }
                )

                val listener = Runnable {
                    try {
                        val provider = cameraProviderFuture.get()
                        providerRef = provider
                        provider.unbindAll()

                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                            .build()
                            .also { it.setAnalyzer(executor, analyzer) }

                        val selector = if (provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        } else {
                            CameraSelector.DEFAULT_BACK_CAMERA
                        }
                        provider.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
                        cameraError = false
                    } catch (_: Exception) {
                        cameraError = true
                    }
                }
                cameraProviderFuture.addListener(listener, mainExecutor)

                onDispose {
                    try {
                        analyzer.reset()
                        providerRef?.unbindAll()
                    } catch (_: Exception) {
                    }
                }
            }

            DisposableEffect(Unit) {
                onDispose {
                    executor.shutdown()
                }
            }

            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )
            // Subtle dark scrim so glowing radar overlay stays crisp
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.22f))
            )
        }

        MotionRadarOverlay(
            telemetry = telemetry,
            antiDiningFilter = antiDiningFilter,
            modifier = Modifier.fillMaxSize()
        )
    }
}
