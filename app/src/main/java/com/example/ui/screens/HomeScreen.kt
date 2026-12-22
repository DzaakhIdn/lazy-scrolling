package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GestureEvent
import com.example.data.GesturePreset
import com.example.data.GestureSettings
import com.example.data.MotionTelemetry
import com.example.data.ScrollTargetApps
import com.example.ui.PermissionStatus

@Composable
fun HomeScreen(
    settings: GestureSettings,
    permissions: PermissionStatus,
    isServiceRunning: Boolean,
    isServicePaused: Boolean,
    isServiceStandby: Boolean,
    foregroundPackage: String?,
    telemetry: MotionTelemetry,
    lastEvent: GestureEvent?,
    onToggleService: () -> Unit,
    onTogglePause: () -> Unit,
    onRequestCameraPermission: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenAppInfoSettings: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onApplyPreset: (GesturePreset) -> Unit,
    onNavigateToLab: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showA11yDialog by remember { mutableStateOf(false) }

    val activeAppName = remember(foregroundPackage, settings.enabledAppGroups) {
        ScrollTargetApps.findMatchingGroup(foregroundPackage, settings.enabledAppGroups)?.displayName
    }

    val statusLabel = when {
        isServiceRunning && isServicePaused -> stringResource(R.string.status_paused)
        isServiceRunning && isServiceStandby -> stringResource(R.string.status_standby)
        isServiceRunning -> stringResource(R.string.status_active)
        permissions.cameraGranted && permissions.accessibilityGranted -> stringResource(R.string.status_ready)
        else -> stringResource(R.string.status_setup_needed)
    }

    val statusContainer = when {
        isServiceRunning && isServicePaused -> MaterialTheme.colorScheme.tertiaryContainer
        isServiceRunning && isServiceStandby -> MaterialTheme.colorScheme.tertiaryContainer
        isServiceRunning -> MaterialTheme.colorScheme.secondaryContainer
        permissions.cameraGranted && permissions.accessibilityGranted -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }

    val statusContent = when {
        isServiceRunning && isServicePaused -> MaterialTheme.colorScheme.onTertiaryContainer
        isServiceRunning && isServiceStandby -> MaterialTheme.colorScheme.onTertiaryContainer
        isServiceRunning -> MaterialTheme.colorScheme.onSecondaryContainer
        permissions.cameraGranted && permissions.accessibilityGranted -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Minimal M3 header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.home_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = statusContainer
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = statusContent,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Primary clean M3 control card
            item {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(statusContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PanTool,
                                    contentDescription = null,
                                    tint = statusContent,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = when {
                                        isServiceRunning && isServicePaused -> stringResource(R.string.scanner_paused_title)
                                        isServiceRunning && isServiceStandby -> stringResource(R.string.scanner_standby_title)
                                        isServiceRunning && activeAppName != null && settings.onlyScrollApps ->
                                            stringResource(R.string.scanner_active_app_title, activeAppName)
                                        isServiceRunning -> stringResource(R.string.scanner_active_title)
                                        else -> stringResource(R.string.scanner_ready_title)
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = when {
                                        isServiceRunning && isServiceStandby -> stringResource(
                                            R.string.scanner_standby_fmt,
                                            ScrollTargetApps.formatActiveGroupNames(settings.enabledAppGroups)
                                        )
                                        isServiceRunning && !isServicePaused -> {
                                            val modeText = stringResource(settings.axisMode.labelRes)
                                            val stateText = stringResource(
                                                if (telemetry.hasMotion) R.string.scanner_motion_detected
                                                else R.string.scanner_waiting
                                            )
                                            stringResource(R.string.scanner_active_fmt, modeText, stateText)
                                        }
                                        else -> stringResource(R.string.hero_caption)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    when {
                                        isServiceRunning -> onToggleService()
                                        !permissions.cameraGranted -> onRequestCameraPermission()
                                        !permissions.accessibilityGranted -> showA11yDialog = true
                                        else -> onToggleService()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("primary_service_button"),
                                shape = RoundedCornerShape(50),
                                colors = if (isServiceRunning) {
                                    ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                        contentColor = MaterialTheme.colorScheme.error
                                    )
                                } else {
                                    ButtonDefaults.buttonColors()
                                }
                            ) {
                                Icon(
                                    imageVector = if (isServiceRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = when {
                                        isServiceRunning -> stringResource(R.string.btn_stop_service)
                                        !permissions.cameraGranted -> stringResource(R.string.btn_allow_camera)
                                        !permissions.accessibilityGranted -> stringResource(R.string.btn_enable_a11y)
                                        else -> stringResource(R.string.btn_start_service)
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (isServiceRunning) {
                                FilledTonalButton(
                                    onClick = onTogglePause,
                                    modifier = Modifier
                                        .height(52.dp)
                                        .testTag("pause_service_button"),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Icon(
                                        imageVector = if (isServicePaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                        contentDescription = stringResource(
                                            if (isServicePaused) R.string.btn_resume_service else R.string.btn_pause_service
                                        ),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        stringResource(
                                            if (isServicePaused) R.string.btn_resume_service else R.string.btn_pause_service
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Helpful Samsung / Android 13+ Restricted Settings Guide (auto-hides once enabled)
            item {
                AnimatedVisibility(visible = !permissions.accessibilityGranted) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = stringResource(R.string.restricted_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }

                            Text(
                                text = stringResource(R.string.restricted_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.9f)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = onOpenAppInfoSettings,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("open_app_info_button"),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.restricted_btn_app_info),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                OutlinedButton(
                                    onClick = onOpenAccessibilitySettings,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("open_accessibility_button"),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = stringResource(R.string.restricted_btn_accessibility),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Grouped M3 Permissions Checklist
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.perm_section_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            PermissionListItem(
                                icon = Icons.Rounded.Videocam,
                                title = stringResource(R.string.perm_camera_title),
                                subtitle = stringResource(R.string.perm_camera_desc),
                                granted = permissions.cameraGranted,
                                testTag = "perm_camera_row",
                                onClick = onRequestCameraPermission
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                            PermissionListItem(
                                icon = Icons.Rounded.AccessibilityNew,
                                title = stringResource(R.string.perm_a11y_title),
                                subtitle = stringResource(R.string.perm_a11y_desc),
                                granted = permissions.accessibilityGranted,
                                testTag = "perm_a11y_row",
                                onClick = { showA11yDialog = true }
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                            PermissionListItem(
                                icon = Icons.Rounded.Notifications,
                                title = stringResource(R.string.perm_notif_title),
                                subtitle = stringResource(R.string.perm_notif_desc),
                                granted = permissions.notificationsGranted,
                                testTag = "perm_notif_row",
                                onClick = onRequestNotificationPermission
                            )
                        }
                    }
                }
            }

            // Quick Presets
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.preset_section_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    val presets = listOf(
                        Triple(GesturePreset.DINING, R.string.preset_dining, Icons.Rounded.Restaurant),
                        Triple(GesturePreset.REELS, R.string.preset_reels, Icons.Rounded.SlowMotionVideo),
                        Triple(GesturePreset.READING, R.string.preset_reading, Icons.Rounded.MenuBook)
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(presets) { (preset, labelRes, icon) ->
                            FilterChip(
                                selected = settings.activePreset == preset,
                                onClick = { onApplyPreset(preset) },
                                label = { Text(stringResource(labelRes)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("preset_${preset.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Compact summary metrics
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.metric_total_scrolls),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = settings.totalScrollCount.toString(),
                                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.metric_last_gesture),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = lastEvent?.let {
                                    "${it.direction.shortArrow} ${stringResource(it.direction.shortWordRes)}"
                                } ?: "–",
                                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Minimal shortcut to try Lab immediately
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onNavigateToLab() }
                        .testTag("open_lab_card"),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Swipe,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.shortcut_lab_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.shortcut_lab_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = stringResource(R.string.nav_lab),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(8.dp)) }
        }
    }

    if (showA11yDialog) {
        AlertDialog(
            onDismissRequest = { showA11yDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.AccessibilityNew,
                    contentDescription = null
                )
            },
            title = {
                Text(stringResource(R.string.perm_dialog_a11y_title))
            },
            text = {
                Text(
                    text = stringResource(R.string.perm_dialog_a11y_body),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showA11yDialog = false
                        onOpenAccessibilitySettings()
                    },
                    modifier = Modifier.testTag("a11y_dialog_confirm")
                ) {
                    Text(stringResource(R.string.perm_dialog_open_settings))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showA11yDialog = false
                        onOpenAppInfoSettings()
                    },
                    modifier = Modifier.testTag("a11y_dialog_app_info")
                ) {
                    Text(stringResource(R.string.perm_dialog_open_app_info))
                }
            }
        )
    }
}

@Composable
private fun PermissionListItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !granted, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (granted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (granted) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = stringResource(R.string.perm_granted),
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Text(
                text = stringResource(R.string.perm_action_enable),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
