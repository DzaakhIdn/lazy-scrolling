package com.example.service

import com.example.data.GestureEvent
import com.example.data.GestureSettings
import com.example.data.MotionTelemetry
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * In-process reactive state bus connecting CameraX gesture analysis,
 * the foreground background-scanning service, the accessibility scroll dispatcher,
 * and the Compose UI.
 */
object GestureRuntimeBus {

    private val _isServiceRunning = MutableStateFlow(false)
    val isServiceRunning: StateFlow<Boolean> = _isServiceRunning.asStateFlow()

    private val _isServicePaused = MutableStateFlow(false)
    val isServicePaused: StateFlow<Boolean> = _isServicePaused.asStateFlow()

    private val _isServiceStandby = MutableStateFlow(false)
    val isServiceStandby: StateFlow<Boolean> = _isServiceStandby.asStateFlow()

    private val _foregroundPackage = MutableStateFlow<String?>(null)
    val foregroundPackage: StateFlow<String?> = _foregroundPackage.asStateFlow()

    private val _isAccessibilityConnected = MutableStateFlow(false)
    val isAccessibilityConnected: StateFlow<Boolean> = _isAccessibilityConnected.asStateFlow()

    private val _liveTelemetry = MutableStateFlow(MotionTelemetry())
    val liveTelemetry: StateFlow<MotionTelemetry> = _liveTelemetry.asStateFlow()

    private val _lastGestureEvent = MutableStateFlow<GestureEvent?>(null)
    val lastGestureEvent: StateFlow<GestureEvent?> = _lastGestureEvent.asStateFlow()

    private val _gestureEvents = MutableSharedFlow<GestureEvent>(extraBufferCapacity = 16)
    val gestureEvents: SharedFlow<GestureEvent> = _gestureEvents.asSharedFlow()

    private val _activeSettings = MutableStateFlow(GestureSettings())
    val activeSettings: StateFlow<GestureSettings> = _activeSettings.asStateFlow()

    private val _sessionScrollCount = MutableStateFlow(0)
    val sessionScrollCount: StateFlow<Int> = _sessionScrollCount.asStateFlow()

    fun setServiceRunning(running: Boolean) {
        _isServiceRunning.value = running
        if (!running) {
            _isServicePaused.value = false
            _isServiceStandby.value = false
            _liveTelemetry.value = MotionTelemetry(isTracking = false)
        }
    }

    fun setServicePaused(paused: Boolean) {
        _isServicePaused.value = paused
    }

    fun setServiceStandby(standby: Boolean) {
        _isServiceStandby.value = standby
        if (standby) {
            _liveTelemetry.value = MotionTelemetry(isTracking = false)
        }
    }

    fun updateForegroundPackage(packageName: String?) {
        _foregroundPackage.value = packageName
    }

    fun setAccessibilityConnected(connected: Boolean) {
        _isAccessibilityConnected.value = connected
    }

    fun updateSettings(settings: GestureSettings) {
        _activeSettings.value = settings
    }

    fun publishTelemetry(telemetry: MotionTelemetry) {
        _liveTelemetry.value = telemetry
    }

    fun emitGesture(event: GestureEvent) {
        _lastGestureEvent.value = event
        _sessionScrollCount.value += 1
        _gestureEvents.tryEmit(event)
    }

    fun resetSessionCount() {
        _sessionScrollCount.value = 0
    }
}
