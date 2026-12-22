package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import com.example.MainActivity
import com.example.R
import com.example.data.GestureEvent
import com.example.data.GestureSettings
import com.example.data.GestureSettingsRepository
import com.example.data.ScrollTargetApps
import com.example.vision.HandMotionAnalyzer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Foreground camera service that keeps hand-gesture detection active while the user
 * watches TikTok, Reels, Shorts, or recipes while eating.
 */
class GestureCameraForegroundService : Service(), LifecycleOwner {

    companion object {
        const val CHANNEL_ID = "geseraja_service_channel"
        const val NOTIFICATION_ID = 4042
        const val ACTION_START = "com.example.action.START_GESTURE_SERVICE"
        const val ACTION_STOP = "com.example.action.STOP_GESTURE_SERVICE"
        const val ACTION_TOGGLE_PAUSE = "com.example.action.TOGGLE_PAUSE_GESTURE_SERVICE"

        fun start(context: Context) {
            val intent = Intent(context, GestureCameraForegroundService::class.java).apply {
                action = ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, GestureCameraForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }

        fun togglePause(context: Context) {
            val intent = Intent(context, GestureCameraForegroundService::class.java).apply {
                action = ACTION_TOGGLE_PAUSE
            }
            context.startService(intent)
        }
    }

    private val lifecycleRegistry = LifecycleRegistry(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var cameraExecutor: ExecutorService
    private lateinit var settingsRepository: GestureSettingsRepository
    private var cameraProvider: ProcessCameraProvider? = null
    private var analyzer: HandMotionAnalyzer? = null
    private var isPaused = false
    private var isCameraBound = false
    private var isStandby = false
    private var activeAppName: String? = null
    private var standbyDebounceJob: Job? = null
    private var toneGenerator: ToneGenerator? = null

    override fun onCreate() {
        super.onCreate()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        cameraExecutor = Executors.newSingleThreadExecutor()
        settingsRepository = GestureSettingsRepository(applicationContext)
        createNotificationChannel()

        serviceScope.launch {
            settingsRepository.settingsFlow.collectLatest { settings ->
                GestureRuntimeBus.updateSettings(settings)
            }
        }

        serviceScope.launch {
            combine(
                GestureRuntimeBus.activeSettings,
                GestureRuntimeBus.foregroundPackage,
                GestureRuntimeBus.isServicePaused,
                GestureRuntimeBus.isServiceRunning
            ) { settings, fgPkg, paused, running ->
                Triple(settings, fgPkg, paused to running)
            }.collectLatest { (settings, fgPkg, state) ->
                val (paused, running) = state
                if (!running) return@collectLatest
                reconcileCameraState(settings, fgPkg, paused)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopCameraAndSelf()
                return START_NOT_STICKY
            }
            ACTION_TOGGLE_PAUSE -> {
                isPaused = !isPaused
                GestureRuntimeBus.setServicePaused(isPaused)
                reconcileCameraState(
                    settings = GestureRuntimeBus.activeSettings.value,
                    fgPkg = GestureRuntimeBus.foregroundPackage.value,
                    paused = isPaused
                )
                return START_STICKY
            }
            else -> {
                isPaused = false
                GestureRuntimeBus.setServicePaused(false)
                GestureRuntimeBus.setServiceRunning(true)
                val settings = GestureRuntimeBus.activeSettings.value
                val fgPkg = GestureRuntimeBus.foregroundPackage.value
                val allowedNow = ScrollTargetApps.shouldScanForApp(fgPkg, settings)
                isStandby = !allowedNow
                activeAppName = ScrollTargetApps.findMatchingGroup(fgPkg, settings.enabledAppGroups)?.displayName
                GestureRuntimeBus.setServiceStandby(isStandby)
                val notification = buildNotification(paused = false, standby = isStandby)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
                if (allowedNow) {
                    bindFrontCamera()
                } else {
                    unbindCamera()
                }
                return START_STICKY
            }
        }
    }

    private fun reconcileCameraState(
        settings: GestureSettings,
        fgPkg: String?,
        paused: Boolean
    ) {
        standbyDebounceJob?.cancel()
        val matchedGroup = ScrollTargetApps.findMatchingGroup(fgPkg, settings.enabledAppGroups)
        activeAppName = matchedGroup?.displayName

        if (paused) {
            isStandby = false
            GestureRuntimeBus.setServiceStandby(false)
            unbindCamera()
            updateNotification()
            return
        }

        val shouldScan = ScrollTargetApps.shouldScanForApp(fgPkg, settings)
        if (shouldScan) {
            isStandby = false
            GestureRuntimeBus.setServiceStandby(false)
            if (!isCameraBound) {
                bindFrontCamera()
            }
            updateNotification()
        } else {
            // Brief debounce avoids flapping the camera during quick system transitions
            standbyDebounceJob = serviceScope.launch {
                if (isCameraBound) delay(600L)
                isStandby = true
                GestureRuntimeBus.setServiceStandby(true)
                unbindCamera()
                updateNotification()
            }
        }
    }

    private fun bindFrontCamera() {
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({
            try {
                val provider = future.get()
                cameraProvider = provider
                provider.unbindAll()

                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                    .build()

                val handAnalyzer = HandMotionAnalyzer(
                    settingsProvider = { GestureRuntimeBus.activeSettings.value },
                    onTelemetry = { telemetry ->
                        if (!isPaused) {
                            GestureRuntimeBus.publishTelemetry(telemetry)
                        }
                    },
                    onGestureDetected = { event ->
                        if (!isPaused) {
                            handleDetectedGesture(event)
                        }
                    }
                )
                analyzer = handAnalyzer
                imageAnalysis.setAnalyzer(cameraExecutor, handAnalyzer)

                val selector = CameraSelector.DEFAULT_FRONT_CAMERA
                if (provider.hasCamera(selector)) {
                    provider.bindToLifecycle(this, selector, imageAnalysis)
                } else {
                    provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, imageAnalysis)
                }
                isCameraBound = true
            } catch (_: Exception) {
                isCameraBound = false
                // Camera unavailable (e.g., emulator without webcam or held by another app)
                stopCameraAndSelf()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun handleDetectedGesture(event: GestureEvent) {
        if (isPaused || isStandby) return
        val settings = GestureRuntimeBus.activeSettings.value
        GestureRuntimeBus.emitGesture(event)
        GestureScrollAccessibilityService.performAction(event.action, settings.scrollDistance)

        serviceScope.launch(Dispatchers.IO) {
            settingsRepository.incrementScrollCount()
        }

        if (settings.hapticFeedback) {
            triggerHaptic(doublePulse = event.action == com.example.data.ScrollAction.DOUBLE_TAP)
        }
        if (settings.soundFeedback) {
            triggerSoftClick()
        }
    }

    private fun triggerHaptic(doublePulse: Boolean = false) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                manager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (doublePulse) {
                    vibrator.vibrate(
                        VibrationEffect.createWaveform(longArrayOf(0L, 28L, 70L, 38L), -1)
                    )
                } else {
                    vibrator.vibrate(VibrationEffect.createOneShot(35L, VibrationEffect.DEFAULT_AMPLITUDE))
                }
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(if (doublePulse) 65L else 35L)
            }
        } catch (_: Exception) {
        }
    }

    private fun triggerSoftClick() {
        try {
            if (toneGenerator == null) {
                toneGenerator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 35)
            }
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 45)
        } catch (_: Exception) {
        }
    }

    private fun unbindCamera() {
        try {
            analyzer?.reset()
            cameraProvider?.unbindAll()
        } catch (_: Exception) {
        } finally {
            isCameraBound = false
        }
    }

    private fun stopCameraAndSelf() {
        standbyDebounceJob?.cancel()
        isStandby = false
        unbindCamera()
        GestureRuntimeBus.setServiceRunning(false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notif_channel_desc)
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(paused: Boolean, standby: Boolean): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val pauseIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, GestureCameraForegroundService::class.java).apply {
                action = ACTION_TOGGLE_PAUSE
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, GestureCameraForegroundService::class.java).apply {
                action = ACTION_STOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val settings = GestureRuntimeBus.activeSettings.value
        val title = when {
            paused -> getString(R.string.notif_title_paused)
            standby -> getString(R.string.notif_title_standby)
            activeAppName != null && settings.onlyScrollApps ->
                getString(R.string.notif_title_active_app, activeAppName)
            else -> getString(R.string.notif_title_active)
        }
        val text = when {
            paused -> getString(R.string.notif_text_paused)
            standby -> getString(
                R.string.notif_text_standby,
                ScrollTargetApps.formatActiveGroupNames(settings.enabledAppGroups)
            )
            else -> getString(R.string.notif_text_active)
        }
        val toggleLabel = getString(if (paused) R.string.notif_action_resume else R.string.notif_action_pause)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setSilent(true)
            .addAction(0, toggleLabel, pauseIntent)
            .addAction(0, getString(R.string.notif_action_stop), stopIntent)
            .build()
    }

    private fun updateNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(paused = isPaused, standby = isStandby))
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        standbyDebounceJob?.cancel()
        unbindCamera()
        GestureRuntimeBus.setServiceRunning(false)
        toneGenerator?.release()
        toneGenerator = null
        cameraExecutor.shutdown()
        serviceScope.cancel()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
    }
}
