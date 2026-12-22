package com.example.ui

import android.Manifest
import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GestureAxisMode
import com.example.data.GestureEvent
import com.example.data.GesturePreset
import com.example.data.GestureSettings
import com.example.data.GestureSettingsRepository
import com.example.data.MotionTelemetry
import com.example.data.ScrollAppGroup
import com.example.data.ScrollDistance
import com.example.service.GestureCameraForegroundService
import com.example.service.GestureRuntimeBus
import com.example.service.GestureScrollAccessibilityService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PermissionStatus(
    val cameraGranted: Boolean = false,
    val accessibilityGranted: Boolean = false,
    val notificationsGranted: Boolean = true
)

class GestureViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GestureSettingsRepository(application.applicationContext)

    val settings: StateFlow<GestureSettings> = repository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = GestureSettings()
        )

    val isServiceRunning: StateFlow<Boolean> = GestureRuntimeBus.isServiceRunning
    val isServicePaused: StateFlow<Boolean> = GestureRuntimeBus.isServicePaused
    val isServiceStandby: StateFlow<Boolean> = GestureRuntimeBus.isServiceStandby
    val foregroundPackage: StateFlow<String?> = GestureRuntimeBus.foregroundPackage
    val telemetry: StateFlow<MotionTelemetry> = GestureRuntimeBus.liveTelemetry
    val lastGestureEvent: StateFlow<GestureEvent?> = GestureRuntimeBus.lastGestureEvent
    val gestureEvents = GestureRuntimeBus.gestureEvents
    val sessionScrollCount: StateFlow<Int> = GestureRuntimeBus.sessionScrollCount

    private val _permissionStatus = MutableStateFlow(readPermissions(application))
    val permissionStatus: StateFlow<PermissionStatus> = _permissionStatus.asStateFlow()

    init {
        viewModelScope.launch {
            settings.collect { current ->
                GestureRuntimeBus.updateSettings(current)
            }
        }
    }

    fun refreshPermissions() {
        _permissionStatus.value = readPermissions(getApplication())
    }

    fun startForegroundService() {
        GestureCameraForegroundService.start(getApplication())
    }

    fun stopForegroundService() {
        GestureCameraForegroundService.stop(getApplication())
    }

    fun togglePauseForegroundService() {
        GestureCameraForegroundService.togglePause(getApplication())
    }

    fun onLabGestureDetected(event: GestureEvent) {
        GestureRuntimeBus.emitGesture(event)
        viewModelScope.launch {
            repository.incrementScrollCount()
        }
    }

    fun applyPreset(preset: GesturePreset) {
        viewModelScope.launch { repository.applyPreset(preset) }
    }

    fun setAxisMode(mode: GestureAxisMode) {
        viewModelScope.launch { repository.updateAxisMode(mode) }
    }

    fun setTwoFingerMode(enabled: Boolean) {
        viewModelScope.launch { repository.updateTwoFingerMode(enabled) }
    }

    fun setLikeGestureEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.updateLikeGestureEnabled(enabled) }
    }

    fun setInvertDirection(invert: Boolean) {
        viewModelScope.launch { repository.updateInvertDirection(invert) }
    }

    fun setSensitivity(value: Int) {
        viewModelScope.launch { repository.updateSensitivity(value) }
    }

    fun setScrollDistance(distance: ScrollDistance) {
        viewModelScope.launch { repository.updateScrollDistance(distance) }
    }

    fun setCooldownMs(ms: Int) {
        viewModelScope.launch { repository.updateCooldownMs(ms) }
    }

    fun setAntiDiningFilter(enabled: Boolean) {
        viewModelScope.launch { repository.updateAntiDiningFilter(enabled) }
    }

    fun setAntiBounceGuard(enabled: Boolean) {
        viewModelScope.launch { repository.updateAntiBounceGuard(enabled) }
    }

    fun setOnlyScrollApps(enabled: Boolean) {
        viewModelScope.launch { repository.updateOnlyScrollApps(enabled) }
    }

    fun toggleAppGroup(group: ScrollAppGroup) {
        viewModelScope.launch { repository.toggleAppGroup(group) }
    }

    fun setHapticFeedback(enabled: Boolean) {
        viewModelScope.launch { repository.updateHapticFeedback(enabled) }
    }

    fun setSoundFeedback(enabled: Boolean) {
        viewModelScope.launch { repository.updateSoundFeedback(enabled) }
    }

    fun resetTotalScrollCount() {
        viewModelScope.launch {
            repository.resetScrollCount()
            GestureRuntimeBus.resetSessionCount()
        }
    }

    private fun readPermissions(context: Context): PermissionStatus {
        val cameraGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val a11yGranted = GestureScrollAccessibilityService.isConnected() ||
            isAccessibilityServiceEnabled(context)

        return PermissionStatus(
            cameraGranted = cameraGranted,
            accessibilityGranted = a11yGranted,
            notificationsGranted = notifGranted
        )
    }

    private fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val expectedComponent = ComponentName(context, GestureScrollAccessibilityService::class.java)
            .flattenToString()
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabledServices.split(':')
            .any { it.equals(expectedComponent, ignoreCase = true) }
    }
}
