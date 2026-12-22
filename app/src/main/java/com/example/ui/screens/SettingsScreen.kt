package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GestureAxisMode
import com.example.data.GestureSettings
import com.example.data.ScrollAppGroup
import com.example.data.ScrollDistance
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: GestureSettings,
    onAxisModeChange: (GestureAxisMode) -> Unit,
    onTwoFingerChange: (Boolean) -> Unit,
    onLikeGestureChange: (Boolean) -> Unit,
    onInvertChange: (Boolean) -> Unit,
    onSensitivityChange: (Int) -> Unit,
    onScrollDistanceChange: (ScrollDistance) -> Unit,
    onCooldownChange: (Int) -> Unit,
    onAntiDiningChange: (Boolean) -> Unit,
    onAntiBounceChange: (Boolean) -> Unit,
    onOnlyScrollAppsChange: (Boolean) -> Unit,
    onToggleAppGroup: (ScrollAppGroup) -> Unit,
    onHapticChange: (Boolean) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onResetCount: () -> Unit,
    modifier: Modifier = Modifier
) {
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
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.settings_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Grouped Gesture Direction Card
            item {
                SettingsGroup(title = stringResource(R.string.settings_group_pattern)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            GestureAxisMode.entries.forEachIndexed { index, mode ->
                                SegmentedButton(
                                    selected = settings.axisMode == mode,
                                    onClick = { onAxisModeChange(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = GestureAxisMode.entries.size
                                    ),
                                    modifier = Modifier.testTag("axis_${mode.name.lowercase()}")
                                ) {
                                    Text(
                                        text = stringResource(mode.shortLabelRes),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Text(
                            text = stringResource(settings.axisMode.descRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    SettingsDivider()

                    ToggleListItem(
                        icon = Icons.Rounded.PanTool,
                        title = stringResource(R.string.settings_two_finger_title),
                        subtitle = stringResource(R.string.settings_two_finger_desc),
                        checked = settings.twoFingerMode,
                        onCheckedChange = onTwoFingerChange,
                        testTag = "toggle_two_finger"
                    )

                    SettingsDivider()

                    ToggleListItem(
                        icon = Icons.Rounded.Favorite,
                        title = stringResource(R.string.settings_like_title),
                        subtitle = stringResource(R.string.settings_like_desc),
                        checked = settings.likeGestureEnabled,
                        onCheckedChange = onLikeGestureChange,
                        testTag = "toggle_like_gesture"
                    )

                    SettingsDivider()

                    ToggleListItem(
                        icon = Icons.Rounded.SwapVert,
                        title = stringResource(R.string.settings_invert_title),
                        subtitle = stringResource(
                            if (settings.invertDirection) R.string.settings_invert_on_desc
                            else R.string.settings_invert_off_desc
                        ),
                        checked = settings.invertDirection,
                        onCheckedChange = onInvertChange,
                        testTag = "toggle_invert"
                    )
                }
            }

            // Calibration Sliders
            item {
                SettingsGroup(title = stringResource(R.string.settings_group_calibration)) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.settings_sensitivity_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${settings.sensitivity}/10",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = settings.sensitivity.toFloat(),
                            onValueChange = { onSensitivityChange(it.roundToInt()) },
                            valueRange = 1f..10f,
                            steps = 8,
                            modifier = Modifier.testTag("slider_sensitivity")
                        )
                    }

                    SettingsDivider()

                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.settings_cooldown_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = stringResource(R.string.settings_cooldown_fmt, settings.cooldownMs / 1000f),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = settings.cooldownMs.toFloat(),
                            onValueChange = { onCooldownChange((it / 100f).roundToInt() * 100) },
                            valueRange = 400f..1800f,
                            steps = 13,
                            modifier = Modifier.testTag("slider_cooldown")
                        )
                    }

                    SettingsDivider()

                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_distance_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            ScrollDistance.entries.forEachIndexed { index, distance ->
                                SegmentedButton(
                                    selected = settings.scrollDistance == distance,
                                    onClick = { onScrollDistanceChange(distance) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = ScrollDistance.entries.size
                                    ),
                                    modifier = Modifier.testTag("distance_${distance.name.lowercase()}")
                                ) {
                                    Text(
                                        text = stringResource(distance.labelRes),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Dining filter & feedback
            item {
                SettingsGroup(title = stringResource(R.string.settings_group_preferences)) {
                    ToggleListItem(
                        icon = Icons.Rounded.Restaurant,
                        title = stringResource(R.string.settings_anti_dining_title),
                        subtitle = stringResource(R.string.settings_anti_dining_desc),
                        checked = settings.antiDiningFilter,
                        onCheckedChange = onAntiDiningChange,
                        testTag = "toggle_anti_dining"
                    )
                    SettingsDivider()
                    ToggleListItem(
                        icon = Icons.Rounded.SwapVert,
                        title = stringResource(R.string.settings_anti_bounce_title),
                        subtitle = stringResource(R.string.settings_anti_bounce_desc),
                        checked = settings.antiBounceGuard,
                        onCheckedChange = onAntiBounceChange,
                        testTag = "toggle_anti_bounce"
                    )
                    SettingsDivider()
                    ToggleListItem(
                        icon = Icons.Rounded.Vibration,
                        title = stringResource(R.string.settings_haptic_title),
                        subtitle = stringResource(R.string.settings_haptic_desc),
                        checked = settings.hapticFeedback,
                        onCheckedChange = onHapticChange,
                        testTag = "toggle_haptic"
                    )
                    SettingsDivider()
                    ToggleListItem(
                        icon = Icons.Rounded.VolumeUp,
                        title = stringResource(R.string.settings_sound_title),
                        subtitle = stringResource(R.string.settings_sound_desc),
                        checked = settings.soundFeedback,
                        onCheckedChange = onSoundChange,
                        testTag = "toggle_sound"
                    )
                }
            }

            // Target scroll apps (auto-standby outside selected apps)
            item {
                SettingsGroup(title = stringResource(R.string.settings_group_target_apps)) {
                    ToggleListItem(
                        icon = Icons.Rounded.Apps,
                        title = stringResource(R.string.settings_only_scroll_apps_title),
                        subtitle = stringResource(R.string.settings_only_scroll_apps_desc),
                        checked = settings.onlyScrollApps,
                        onCheckedChange = onOnlyScrollAppsChange,
                        testTag = "toggle_only_scroll_apps"
                    )

                    if (settings.onlyScrollApps) {
                        SettingsDivider()
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ScrollAppGroup.entries.forEach { group ->
                                    val selected = group in settings.enabledAppGroups
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onToggleAppGroup(group) },
                                        label = { Text(stringResource(group.labelRes)) },
                                        leadingIcon = if (selected) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("target_app_${group.name.lowercase()}")
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.settings_target_apps_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Data & Privacy
            item {
                SettingsGroup(title = stringResource(R.string.settings_group_data)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.settings_stats_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = stringResource(R.string.settings_stats_fmt, settings.totalScrollCount),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = onResetCount,
                            modifier = Modifier.testTag("reset_scroll_count_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(stringResource(R.string.settings_reset))
                        }
                    }
                    SettingsDivider()
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.settings_privacy_badge),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column { content() }
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    )
}

@Composable
private fun ToggleListItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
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
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
