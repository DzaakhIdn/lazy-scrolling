package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.gestureDataStore: DataStore<Preferences> by preferencesDataStore(name = "geseraja_prefs")

class GestureSettingsRepository(private val context: Context) {

    private object Keys {
        val AXIS_MODE = stringPreferencesKey("axis_mode")
        val TWO_FINGER_MODE = booleanPreferencesKey("two_finger_mode")
        val LIKE_GESTURE_ENABLED = booleanPreferencesKey("like_gesture_enabled")
        val INVERT_DIRECTION = booleanPreferencesKey("invert_direction")
        val SENSITIVITY = intPreferencesKey("sensitivity")
        val SCROLL_DISTANCE = stringPreferencesKey("scroll_distance")
        val COOLDOWN_MS = intPreferencesKey("cooldown_ms")
        val ANTI_DINING_FILTER = booleanPreferencesKey("anti_dining_filter")
        val ANTI_BOUNCE_GUARD = booleanPreferencesKey("anti_bounce_guard")
        val ONLY_SCROLL_APPS = booleanPreferencesKey("only_scroll_apps")
        val ENABLED_APP_GROUPS = stringSetPreferencesKey("enabled_app_groups")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val SOUND_FEEDBACK = booleanPreferencesKey("sound_feedback")
        val ACTIVE_PRESET = stringPreferencesKey("active_preset")
        val TOTAL_SCROLL_COUNT = intPreferencesKey("total_scroll_count")
    }

    val settingsFlow: Flow<GestureSettings> = context.gestureDataStore.data.map { prefs ->
        GestureSettings(
            axisMode = prefs[Keys.AXIS_MODE]?.let { name ->
                GestureAxisMode.entries.firstOrNull { it.name == name }
            } ?: GestureAxisMode.VERTICAL,
            twoFingerMode = prefs[Keys.TWO_FINGER_MODE] ?: true,
            likeGestureEnabled = prefs[Keys.LIKE_GESTURE_ENABLED] ?: true,
            invertDirection = prefs[Keys.INVERT_DIRECTION] ?: false,
            sensitivity = (prefs[Keys.SENSITIVITY] ?: 6).coerceIn(1, 10),
            scrollDistance = prefs[Keys.SCROLL_DISTANCE]?.let { name ->
                ScrollDistance.entries.firstOrNull { it.name == name }
            } ?: ScrollDistance.MEDIUM,
            cooldownMs = (prefs[Keys.COOLDOWN_MS] ?: 950).coerceIn(400, 1800),
            antiDiningFilter = prefs[Keys.ANTI_DINING_FILTER] ?: true,
            antiBounceGuard = prefs[Keys.ANTI_BOUNCE_GUARD] ?: true,
            onlyScrollApps = prefs[Keys.ONLY_SCROLL_APPS] ?: true,
            enabledAppGroups = prefs[Keys.ENABLED_APP_GROUPS]?.let { saved ->
                saved.mapNotNull { name ->
                    ScrollAppGroup.entries.firstOrNull { it.name == name }
                }.toSet().ifEmpty { ScrollAppGroup.DEFAULT_GROUPS }
            } ?: ScrollAppGroup.DEFAULT_GROUPS,
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            soundFeedback = prefs[Keys.SOUND_FEEDBACK] ?: false,
            activePreset = prefs[Keys.ACTIVE_PRESET]?.let { name ->
                GesturePreset.entries.firstOrNull { it.name == name }
            } ?: GesturePreset.DINING,
            totalScrollCount = prefs[Keys.TOTAL_SCROLL_COUNT] ?: 0
        )
    }

    suspend fun updateAxisMode(mode: GestureAxisMode) {
        context.gestureDataStore.edit {
            it[Keys.AXIS_MODE] = mode.name
            it[Keys.ACTIVE_PRESET] = GesturePreset.CUSTOM.name
        }
    }

    suspend fun updateTwoFingerMode(enabled: Boolean) {
        context.gestureDataStore.edit {
            it[Keys.TWO_FINGER_MODE] = enabled
        }
    }

    suspend fun updateLikeGestureEnabled(enabled: Boolean) {
        context.gestureDataStore.edit {
            it[Keys.LIKE_GESTURE_ENABLED] = enabled
        }
    }

    suspend fun updateInvertDirection(invert: Boolean) {
        context.gestureDataStore.edit {
            it[Keys.INVERT_DIRECTION] = invert
            it[Keys.ACTIVE_PRESET] = GesturePreset.CUSTOM.name
        }
    }

    suspend fun updateSensitivity(value: Int) {
        context.gestureDataStore.edit {
            it[Keys.SENSITIVITY] = value.coerceIn(1, 10)
            it[Keys.ACTIVE_PRESET] = GesturePreset.CUSTOM.name
        }
    }

    suspend fun updateScrollDistance(distance: ScrollDistance) {
        context.gestureDataStore.edit {
            it[Keys.SCROLL_DISTANCE] = distance.name
            it[Keys.ACTIVE_PRESET] = GesturePreset.CUSTOM.name
        }
    }

    suspend fun updateCooldownMs(ms: Int) {
        context.gestureDataStore.edit {
            it[Keys.COOLDOWN_MS] = ms.coerceIn(400, 1800)
            it[Keys.ACTIVE_PRESET] = GesturePreset.CUSTOM.name
        }
    }

    suspend fun updateAntiDiningFilter(enabled: Boolean) {
        context.gestureDataStore.edit {
            it[Keys.ANTI_DINING_FILTER] = enabled
            it[Keys.ACTIVE_PRESET] = GesturePreset.CUSTOM.name
        }
    }

    suspend fun updateAntiBounceGuard(enabled: Boolean) {
        context.gestureDataStore.edit {
            it[Keys.ANTI_BOUNCE_GUARD] = enabled
        }
    }

    suspend fun updateOnlyScrollApps(enabled: Boolean) {
        context.gestureDataStore.edit {
            it[Keys.ONLY_SCROLL_APPS] = enabled
        }
    }

    suspend fun toggleAppGroup(group: ScrollAppGroup) {
        context.gestureDataStore.edit { prefs ->
            val current = prefs[Keys.ENABLED_APP_GROUPS]?.mapNotNull { name ->
                ScrollAppGroup.entries.firstOrNull { it.name == name }
            }?.toMutableSet() ?: ScrollAppGroup.DEFAULT_GROUPS.toMutableSet()

            if (group in current) {
                // Keep at least one target app active so auto-standby never becomes permanently dead
                if (current.size > 1) {
                    current.remove(group)
                }
            } else {
                current.add(group)
            }
            prefs[Keys.ENABLED_APP_GROUPS] = current.map { it.name }.toSet()
        }
    }

    suspend fun updateHapticFeedback(enabled: Boolean) {
        context.gestureDataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun updateSoundFeedback(enabled: Boolean) {
        context.gestureDataStore.edit { it[Keys.SOUND_FEEDBACK] = enabled }
    }

    suspend fun applyPreset(preset: GesturePreset) {
        context.gestureDataStore.edit {
            it[Keys.ACTIVE_PRESET] = preset.name
            when (preset) {
                GesturePreset.DINING -> {
                    it[Keys.AXIS_MODE] = GestureAxisMode.VERTICAL.name
                    it[Keys.TWO_FINGER_MODE] = true
                    it[Keys.LIKE_GESTURE_ENABLED] = true
                    it[Keys.SENSITIVITY] = 6
                    it[Keys.SCROLL_DISTANCE] = ScrollDistance.MEDIUM.name
                    it[Keys.COOLDOWN_MS] = 900
                    it[Keys.ANTI_DINING_FILTER] = true
                    it[Keys.ANTI_BOUNCE_GUARD] = true
                    it[Keys.INVERT_DIRECTION] = false
                }
                GesturePreset.REELS -> {
                    it[Keys.AXIS_MODE] = GestureAxisMode.VERTICAL.name
                    it[Keys.TWO_FINGER_MODE] = true
                    it[Keys.LIKE_GESTURE_ENABLED] = true
                    it[Keys.SENSITIVITY] = 7
                    it[Keys.SCROLL_DISTANCE] = ScrollDistance.LONG.name
                    it[Keys.COOLDOWN_MS] = 720
                    it[Keys.ANTI_DINING_FILTER] = true
                    it[Keys.ANTI_BOUNCE_GUARD] = true
                    it[Keys.INVERT_DIRECTION] = false
                }
                GesturePreset.READING -> {
                    it[Keys.AXIS_MODE] = GestureAxisMode.VERTICAL.name
                    it[Keys.TWO_FINGER_MODE] = true
                    it[Keys.LIKE_GESTURE_ENABLED] = false
                    it[Keys.SENSITIVITY] = 5
                    it[Keys.SCROLL_DISTANCE] = ScrollDistance.SHORT.name
                    it[Keys.COOLDOWN_MS] = 1100
                    it[Keys.ANTI_DINING_FILTER] = true
                    it[Keys.ANTI_BOUNCE_GUARD] = true
                    it[Keys.INVERT_DIRECTION] = false
                }
                GesturePreset.CUSTOM -> Unit
            }
        }
    }

    suspend fun incrementScrollCount() {
        context.gestureDataStore.edit { prefs ->
            prefs[Keys.TOTAL_SCROLL_COUNT] = (prefs[Keys.TOTAL_SCROLL_COUNT] ?: 0) + 1
        }
    }

    suspend fun resetScrollCount() {
        context.gestureDataStore.edit { it[Keys.TOTAL_SCROLL_COUNT] = 0 }
    }
}
