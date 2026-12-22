package com.example

import android.content.Context
import android.view.accessibility.AccessibilityEvent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.GestureSettings
import com.example.data.GestureSettingsRepository
import com.example.data.MotionTelemetry
import com.example.data.ScrollAppGroup
import com.example.data.ScrollTargetApps
import com.example.service.GestureRuntimeBus
import com.example.service.GestureScrollAccessibilityService
import com.example.ui.PermissionStatus
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.GeserAjaTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GeserAjaScrollAppsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Before
    fun resetBus() {
        GestureRuntimeBus.setServiceRunning(false)
        GestureRuntimeBus.updateForegroundPackage(null)
        GestureRuntimeBus.updateSettings(GestureSettings())
    }

    @Test
    fun `matches default scroll apps Instagram TikTok and YouTube`() {
        val defaults = ScrollAppGroup.DEFAULT_GROUPS

        assertEquals(ScrollAppGroup.INSTAGRAM, ScrollTargetApps.findMatchingGroup("com.instagram.android", defaults))
        assertEquals(ScrollAppGroup.INSTAGRAM, ScrollTargetApps.findMatchingGroup("com.instagram.lite", defaults))
        assertEquals(ScrollAppGroup.TIKTOK, ScrollTargetApps.findMatchingGroup("com.zhiliaoapp.musically", defaults))
        assertEquals(ScrollAppGroup.TIKTOK, ScrollTargetApps.findMatchingGroup("com.ss.android.ugc.trill", defaults))
        assertEquals(ScrollAppGroup.TIKTOK, ScrollTargetApps.findMatchingGroup("com.zhiliaoapp.musically.go", defaults))
        assertEquals(ScrollAppGroup.YOUTUBE, ScrollTargetApps.findMatchingGroup("com.google.android.youtube", defaults))
    }

    @Test
    fun `rejects non-scroll apps when onlyScrollApps is enabled`() {
        val settings = GestureSettings(onlyScrollApps = true, enabledAppGroups = ScrollAppGroup.DEFAULT_GROUPS)

        val nonScrollApps = listOf(
            "com.whatsapp",
            "com.android.chrome",
            "com.sec.android.app.launcher",
            "com.android.settings",
            "com.aistudio.geseraja.kpwrmz",
            "com.instagram.barcelona", // Threads is disabled by default
            "",
            null
        )

        nonScrollApps.forEach { pkg ->
            assertFalse("Expected $pkg to be blocked", ScrollTargetApps.shouldScanForApp(pkg, settings))
        }
    }

    @Test
    fun `allows all apps when onlyScrollApps is disabled`() {
        val settings = GestureSettings(onlyScrollApps = false)

        assertTrue(ScrollTargetApps.shouldScanForApp("com.whatsapp", settings))
        assertTrue(ScrollTargetApps.shouldScanForApp("com.android.chrome", settings))
        assertTrue(ScrollTargetApps.shouldScanForApp(null, settings))
    }

    @Test
    fun `respects customized enabled app groups`() {
        val customGroups = setOf(ScrollAppGroup.TIKTOK, ScrollAppGroup.THREADS)
        val settings = GestureSettings(onlyScrollApps = true, enabledAppGroups = customGroups)

        assertTrue(ScrollTargetApps.shouldScanForApp("com.zhiliaoapp.musically", settings))
        assertTrue(ScrollTargetApps.shouldScanForApp("com.instagram.barcelona", settings))
        assertFalse(ScrollTargetApps.shouldScanForApp("com.google.android.youtube", settings))
        assertFalse(ScrollTargetApps.shouldScanForApp("com.instagram.android", settings))
    }

    @Test
    fun `ignores transient system overlays and keyboards`() {
        assertTrue(ScrollTargetApps.shouldIgnoreTransientPackage("android"))
        assertTrue(ScrollTargetApps.shouldIgnoreTransientPackage("com.android.systemui"))
        assertTrue(ScrollTargetApps.shouldIgnoreTransientPackage("com.google.android.inputmethod.latin"))
        assertTrue(ScrollTargetApps.shouldIgnoreTransientPackage("com.samsung.android.honeyboard"))
        assertTrue(ScrollTargetApps.shouldIgnoreTransientPackage("com.google.android.permissioncontroller"))
        assertTrue(ScrollTargetApps.shouldIgnoreTransientPackage(""))
        assertTrue(ScrollTargetApps.shouldIgnoreTransientPackage(null))

        assertFalse(ScrollTargetApps.shouldIgnoreTransientPackage("com.instagram.android"))
        assertFalse(ScrollTargetApps.shouldIgnoreTransientPackage("com.whatsapp"))
    }

    @Test
    fun `formats active app group names cleanly`() {
        assertEquals("–", ScrollTargetApps.formatActiveGroupNames(emptySet()))
        assertEquals("TikTok", ScrollTargetApps.formatActiveGroupNames(setOf(ScrollAppGroup.TIKTOK)))
        assertEquals(
            "Instagram, TikTok, YouTube",
            ScrollTargetApps.formatActiveGroupNames(ScrollAppGroup.DEFAULT_GROUPS)
        )
        assertEquals(
            "Instagram, TikTok +3",
            ScrollTargetApps.formatActiveGroupNames(
                setOf(
                    ScrollAppGroup.INSTAGRAM,
                    ScrollAppGroup.TIKTOK,
                    ScrollAppGroup.YOUTUBE,
                    ScrollAppGroup.THREADS,
                    ScrollAppGroup.X
                )
            )
        )
    }

    @Test
    fun `accessibility service filters events safely and updates foreground package`() {
        val service = GestureScrollAccessibilityService()

        // Valid window switch to TikTok
        val tiktokEvent = AccessibilityEvent(AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED).apply {
            packageName = "com.zhiliaoapp.musically"
        }
        service.onAccessibilityEvent(tiktokEvent)
        assertEquals("com.zhiliaoapp.musically", GestureRuntimeBus.foregroundPackage.value)

        // Notification shade overlay must NOT overwrite active scroll app
        val sysUiEvent = AccessibilityEvent(AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED).apply {
            packageName = "com.android.systemui"
        }
        service.onAccessibilityEvent(sysUiEvent)
        assertEquals("com.zhiliaoapp.musically", GestureRuntimeBus.foregroundPackage.value)

        // Keyboard overlay must NOT overwrite active scroll app
        val imeEvent = AccessibilityEvent(AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED).apply {
            packageName = "com.samsung.android.honeyboard"
        }
        service.onAccessibilityEvent(imeEvent)
        assertEquals("com.zhiliaoapp.musically", GestureRuntimeBus.foregroundPackage.value)

        // Scroll event (non-window-state-change) must be ignored
        val scrollEvent = AccessibilityEvent(AccessibilityEvent.TYPE_VIEW_SCROLLED).apply {
            packageName = "com.whatsapp"
        }
        service.onAccessibilityEvent(scrollEvent)
        assertEquals("com.zhiliaoapp.musically", GestureRuntimeBus.foregroundPackage.value)

        // Real window switch to WhatsApp updates foreground package cleanly
        val waEvent = AccessibilityEvent(AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED).apply {
            packageName = "com.whatsapp"
        }
        service.onAccessibilityEvent(waEvent)
        assertEquals("com.whatsapp", GestureRuntimeBus.foregroundPackage.value)
    }

    @Test
    fun `runtime bus resets standby state when service stops`() {
        GestureRuntimeBus.setServiceRunning(true)
        GestureRuntimeBus.setServiceStandby(true)
        assertTrue(GestureRuntimeBus.isServiceRunning.value)
        assertTrue(GestureRuntimeBus.isServiceStandby.value)

        GestureRuntimeBus.setServiceRunning(false)
        assertFalse(GestureRuntimeBus.isServiceRunning.value)
        assertFalse(GestureRuntimeBus.isServiceStandby.value)
        assertNull(GestureRuntimeBus.lastGestureEvent.value)
    }

    @Test
    fun `settings repository persists target apps and keeps at least one selected`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = GestureSettingsRepository(context)

        val initial = repo.settingsFlow.first()
        assertTrue(initial.onlyScrollApps)
        assertEquals(ScrollAppGroup.DEFAULT_GROUPS, initial.enabledAppGroups)

        // Toggle Threads on and YouTube off
        repo.toggleAppGroup(ScrollAppGroup.THREADS)
        repo.toggleAppGroup(ScrollAppGroup.YOUTUBE)
        val updated = repo.settingsFlow.first()
        assertTrue(ScrollAppGroup.THREADS in updated.enabledAppGroups)
        assertFalse(ScrollAppGroup.YOUTUBE in updated.enabledAppGroups)

        // Try removing down to 0 — last remaining app must remain enabled
        repo.toggleAppGroup(ScrollAppGroup.INSTAGRAM)
        repo.toggleAppGroup(ScrollAppGroup.TIKTOK)
        repo.toggleAppGroup(ScrollAppGroup.THREADS)
        val guarded = repo.settingsFlow.first()
        assertEquals(1, guarded.enabledAppGroups.size)

        // Toggle master switch off and back on
        repo.updateOnlyScrollApps(false)
        assertFalse(repo.settingsFlow.first().onlyScrollApps)
        repo.updateOnlyScrollApps(true)
        assertTrue(repo.settingsFlow.first().onlyScrollApps)
    }

    @Test
    fun `home screen displays standby status when outside target scroll apps`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        composeTestRule.setContent {
            GeserAjaTheme {
                HomeScreen(
                    settings = GestureSettings(onlyScrollApps = true),
                    permissions = PermissionStatus(cameraGranted = true, accessibilityGranted = true),
                    isServiceRunning = true,
                    isServicePaused = false,
                    isServiceStandby = true,
                    foregroundPackage = "com.whatsapp",
                    telemetry = MotionTelemetry(),
                    lastEvent = null,
                    onToggleService = {},
                    onTogglePause = {},
                    onRequestCameraPermission = {},
                    onOpenAccessibilitySettings = {},
                    onOpenAppInfoSettings = {},
                    onRequestNotificationPermission = {},
                    onApplyPreset = {},
                    onNavigateToLab = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(context.getString(R.string.status_standby)).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.scanner_standby_title)).assertIsDisplayed()
    }

    @Test
    fun `home screen displays active app name when inside TikTok`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        composeTestRule.setContent {
            GeserAjaTheme {
                HomeScreen(
                    settings = GestureSettings(onlyScrollApps = true),
                    permissions = PermissionStatus(cameraGranted = true, accessibilityGranted = true),
                    isServiceRunning = true,
                    isServicePaused = false,
                    isServiceStandby = false,
                    foregroundPackage = "com.zhiliaoapp.musically",
                    telemetry = MotionTelemetry(isTracking = true),
                    lastEvent = null,
                    onToggleService = {},
                    onTogglePause = {},
                    onRequestCameraPermission = {},
                    onOpenAccessibilitySettings = {},
                    onOpenAppInfoSettings = {},
                    onRequestNotificationPermission = {},
                    onApplyPreset = {},
                    onNavigateToLab = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        val expected = context.getString(R.string.scanner_active_app_title, "TikTok")
        composeTestRule.onNodeWithText(expected).assertIsDisplayed()
    }

    @Test
    fun `settings screen shows target app toggle and invokes callbacks`() {
        var toggledOnlyScroll: Boolean? = null
        var toggledGroup: ScrollAppGroup? = null

        composeTestRule.setContent {
            GeserAjaTheme {
                SettingsScreen(
                    settings = GestureSettings(onlyScrollApps = true),
                    onAxisModeChange = {},
                    onTwoFingerChange = {},
                    onLikeGestureChange = {},
                    onInvertChange = {},
                    onSensitivityChange = {},
                    onScrollDistanceChange = {},
                    onCooldownChange = {},
                    onAntiDiningChange = {},
                    onAntiBounceChange = {},
                    onOnlyScrollAppsChange = { toggledOnlyScroll = it },
                    onToggleAppGroup = { toggledGroup = it },
                    onHapticChange = {},
                    onSoundChange = {},
                    onResetCount = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("toggle_only_scroll_apps"))
        composeTestRule.onNodeWithTag("toggle_only_scroll_apps").performClick()
        assertEquals(false, toggledOnlyScroll)

        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("target_app_threads"))
        composeTestRule.onNodeWithTag("target_app_threads").performClick()
        assertNotNull(toggledGroup)
        assertEquals(ScrollAppGroup.THREADS, toggledGroup)
    }
}
