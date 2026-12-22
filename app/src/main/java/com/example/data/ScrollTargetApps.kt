package com.example.data

import androidx.annotation.StringRes
import com.example.R

/**
 * Supported scroll-based app groups for auto-activation.
 * Package names are matched strictly via AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
 * without reading any screen content (canRetrieveWindowContent stays false).
 */
enum class ScrollAppGroup(
    @StringRes val labelRes: Int,
    val displayName: String,
    val packages: Set<String>
) {
    INSTAGRAM(
        labelRes = R.string.target_app_instagram,
        displayName = "Instagram",
        packages = setOf(
            "com.instagram.android",
            "com.instagram.lite"
        )
    ),
    TIKTOK(
        labelRes = R.string.target_app_tiktok,
        displayName = "TikTok",
        packages = setOf(
            "com.zhiliaoapp.musically",
            "com.ss.android.ugc.trill",
            "com.zhiliaoapp.musically.go",
            "com.ss.android.ugc.trill.go"
        )
    ),
    YOUTUBE(
        labelRes = R.string.target_app_youtube,
        displayName = "YouTube",
        packages = setOf(
            "com.google.android.youtube"
        )
    ),
    THREADS(
        labelRes = R.string.target_app_threads,
        displayName = "Threads",
        packages = setOf(
            "com.instagram.barcelona"
        )
    ),
    FACEBOOK(
        labelRes = R.string.target_app_facebook,
        displayName = "Facebook",
        packages = setOf(
            "com.facebook.katana",
            "com.facebook.lite"
        )
    ),
    X(
        labelRes = R.string.target_app_x,
        displayName = "X",
        packages = setOf(
            "com.twitter.android"
        )
    ),
    REDDIT(
        labelRes = R.string.target_app_reddit,
        displayName = "Reddit",
        packages = setOf(
            "com.reddit.frontpage"
        )
    );

    companion object {
        val DEFAULT_GROUPS: Set<ScrollAppGroup> = setOf(INSTAGRAM, TIKTOK, YOUTUBE)
    }
}

object ScrollTargetApps {

    /**
     * Transient system windows (notification shade, volume bar, keyboards, permission prompts)
     * that briefly emit window state changes while the user is still inside their scroll app.
     * Ignoring these prevents the camera from flickering on/off mid-video.
     */
    private val IGNORED_TRANSIENT_PACKAGES = setOf(
        "android",
        "com.android.systemui",
        "com.google.android.permissioncontroller",
        "com.android.permissioncontroller",
        "com.samsung.android.app.smartcapture",
        "com.samsung.android.honeyboard",
        "com.samsung.android.inputmethod",
        "com.google.android.inputmethod.latin",
        "com.touchtype.swiftkey",
        "com.microsoft.swiftkey"
    )

    fun shouldIgnoreTransientPackage(packageName: String?): Boolean {
        if (packageName.isNullOrBlank()) return true
        if (packageName in IGNORED_TRANSIENT_PACKAGES) return true
        val lower = packageName.lowercase()
        return lower.contains("inputmethod") ||
            lower.endsWith(".honeyboard") ||
            lower.contains("keyboard")
    }

    fun findMatchingGroup(
        packageName: String?,
        enabledGroups: Set<ScrollAppGroup>
    ): ScrollAppGroup? {
        if (packageName.isNullOrBlank() || enabledGroups.isEmpty()) return null
        return enabledGroups.firstOrNull { group -> packageName in group.packages }
    }

    fun isAllowedPackage(
        packageName: String?,
        enabledGroups: Set<ScrollAppGroup>
    ): Boolean = findMatchingGroup(packageName, enabledGroups) != null

    fun shouldScanForApp(
        packageName: String?,
        settings: GestureSettings
    ): Boolean {
        if (!settings.onlyScrollApps) return true
        return isAllowedPackage(packageName, settings.enabledAppGroups)
    }

    fun formatActiveGroupNames(enabledGroups: Set<ScrollAppGroup>): String {
        val ordered = ScrollAppGroup.entries.filter { it in enabledGroups }
        if (ordered.isEmpty()) return "–"
        return when {
            ordered.size <= 3 -> ordered.joinToString(", ") { it.displayName }
            else -> ordered.take(2).joinToString(", ") { it.displayName } + " +${ordered.size - 2}"
        }
    }
}
