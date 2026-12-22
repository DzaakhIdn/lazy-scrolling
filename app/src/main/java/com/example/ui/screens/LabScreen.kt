package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.scale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DemoFeedData
import com.example.data.DiningFeedItem
import com.example.data.GestureEvent
import com.example.data.GestureSettings
import com.example.data.MotionTelemetry
import com.example.data.ScrollAction
import com.example.ui.components.CameraRadarPreview
import com.example.ui.components.MotionRadarOverlay
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Composable
fun LabScreen(
    settings: GestureSettings,
    cameraGranted: Boolean,
    isServiceRunning: Boolean,
    serviceTelemetry: MotionTelemetry,
    serviceGestureEvents: Flow<GestureEvent>,
    onRequestCameraPermission: () -> Unit,
    onLabGestureDetected: (GestureEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val items = remember { DemoFeedData.items }
    val pagerState = rememberPagerState(pageCount = { items.size })

    var isVideoCardMode by remember { mutableStateOf(false) }
    var localTelemetry by remember { mutableStateOf(MotionTelemetry()) }
    var bannerEvent by remember { mutableStateOf<GestureEvent?>(null) }
    var bannerVisible by remember { mutableStateOf(false) }
    var showHeartPop by remember { mutableStateOf(false) }
    var likedIds by remember { mutableStateOf(setOf<Int>()) }

    val activeTelemetry = if (isServiceRunning) serviceTelemetry else localTelemetry

    fun currentVisibleItemId(): Int {
        return if (isVideoCardMode) {
            items.getOrNull(pagerState.currentPage)?.id ?: items.first().id
        } else {
            val idx = listState.firstVisibleItemIndex.coerceIn(0, items.lastIndex)
            items[idx].id
        }
    }

    suspend fun performFeedAction(action: ScrollAction) {
        when (action) {
            ScrollAction.DOUBLE_TAP -> {
                val targetId = currentVisibleItemId()
                likedIds = likedIds + targetId
                showHeartPop = true
            }
            ScrollAction.SCROLL_DOWN, ScrollAction.SCROLL_UP -> {
                if (isVideoCardMode) {
                    val target = when (action) {
                        ScrollAction.SCROLL_DOWN -> (pagerState.currentPage + 1).coerceAtMost(items.lastIndex)
                        else -> (pagerState.currentPage - 1).coerceAtLeast(0)
                    }
                    pagerState.animateScrollToPage(target)
                } else {
                    val px = 720f * settings.scrollDistance.screenFraction * 1.4f
                    val delta = if (action == ScrollAction.SCROLL_DOWN) px else -px
                    listState.animateScrollBy(delta)
                }
            }
        }
    }

    fun triggerBanner(event: GestureEvent) {
        bannerEvent = event
        bannerVisible = true
        coroutineScope.launch { performFeedAction(event.action) }
    }

    LaunchedEffect(isServiceRunning) {
        if (isServiceRunning) {
            serviceGestureEvents.collect { event -> triggerBanner(event) }
        }
    }

    LaunchedEffect(bannerEvent?.id, bannerVisible) {
        if (bannerVisible) {
            delay(1600)
            bannerVisible = false
        }
    }

    LaunchedEffect(showHeartPop) {
        if (showHeartPop) {
            delay(850)
            showHeartPop = false
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.lab_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.lab_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Minimal camera preview card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(108.dp)
                            .height(128.dp)
                    ) {
                        when {
                            !cameraGranted -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VideocamOff,
                                        contentDescription = stringResource(R.string.lab_camera_off_title),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            isServiceRunning -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                ) {
                                    MotionRadarOverlay(
                                        telemetry = activeTelemetry,
                                        antiDiningFilter = settings.antiDiningFilter,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(6.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.lab_bg_active),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            else -> {
                                CameraRadarPreview(
                                    enabled = true,
                                    settingsProvider = { settings },
                                    onTelemetry = { localTelemetry = it },
                                    onGestureDetected = { event ->
                                        onLabGestureDetected(event)
                                        triggerBanner(event)
                                    },
                                    telemetry = activeTelemetry,
                                    antiDiningFilter = settings.antiDiningFilter,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Videocam,
                                contentDescription = null,
                                tint = if (cameraGranted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = when {
                                    !cameraGranted -> stringResource(R.string.lab_camera_off_title)
                                    activeTelemetry.hasMotion -> stringResource(R.string.lab_motion_detected)
                                    else -> stringResource(R.string.lab_ready_scan)
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Text(
                            text = if (cameraGranted) {
                                stringResource(
                                    R.string.lab_pattern_fmt,
                                    stringResource(settings.axisMode.labelRes)
                                )
                            } else {
                                stringResource(R.string.lab_camera_off)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )

                        if (!cameraGranted) {
                            Button(
                                onClick = onRequestCameraPermission,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("lab_enable_camera_button"),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(stringResource(R.string.lab_turn_on_camera))
                            }
                        } else {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        coroutineScope.launch { performFeedAction(ScrollAction.SCROLL_UP) }
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("lab_test_up_button"),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowUpward,
                                        contentDescription = stringResource(R.string.lab_test_scroll_up),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(stringResource(R.string.lab_btn_up), maxLines = 1)
                                }
                                FilledTonalButton(
                                    onClick = {
                                        coroutineScope.launch { performFeedAction(ScrollAction.SCROLL_DOWN) }
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("lab_test_down_button"),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowDownward,
                                        contentDescription = stringResource(R.string.lab_test_scroll_down),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(stringResource(R.string.lab_btn_down), maxLines = 1)
                                }
                                FilledTonalIconButton(
                                    onClick = {
                                        coroutineScope.launch { performFeedAction(ScrollAction.DOUBLE_TAP) }
                                    },
                                    modifier = Modifier.testTag("lab_test_like_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Favorite,
                                        contentDescription = stringResource(R.string.lab_btn_like),
                                        tint = Color(0xFFE53955),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !isVideoCardMode,
                    onClick = { isVideoCardMode = false },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = {
                        Icon(
                            Icons.Rounded.ViewAgenda,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.testTag("lab_mode_article")
                ) {
                    Text(stringResource(R.string.lab_mode_article))
                }
                SegmentedButton(
                    selected = isVideoCardMode,
                    onClick = { isVideoCardMode = true },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = {
                        Icon(
                            Icons.Rounded.ViewCarousel,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.testTag("lab_mode_video")
                ) {
                    Text(stringResource(R.string.lab_mode_video))
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (isVideoCardMode) {
                    VerticalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(24.dp))
                    ) { page ->
                        val item = items[page]
                        FullCardFeedSlide(
                            item = item,
                            index = page + 1,
                            total = items.size,
                            liked = item.id in likedIds
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 20.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(items, key = { it.id }) { item ->
                            ArticleFeedCard(item = item, liked = item.id in likedIds)
                        }
                    }
                }

                // Popping heart animation on Like (double tap)
                androidx.compose.animation.AnimatedVisibility(
                    visible = showHeartPop,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = stringResource(R.string.lab_liked_badge),
                        tint = Color(0xFFE53955),
                        modifier = Modifier
                            .size(96.dp)
                            .scale(1.08f)
                    )
                }

                this@Column.AnimatedVisibility(
                    visible = bannerVisible && bannerEvent != null,
                    enter = fadeIn() + slideInVertically { -it / 2 },
                    exit = fadeOut() + slideOutVertically { -it / 2 },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                ) {
                    bannerEvent?.let { ev ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.inverseSurface,
                            shadowElevation = 4.dp
                        ) {
                            Text(
                                text = "${ev.direction.shortArrow} ${stringResource(ev.direction.labelRes)} • ${stringResource(ev.action.labelRes)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.inverseOnSurface,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArticleFeedCard(item: DiningFeedItem, liked: Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column {
            Box {
                Image(
                    painter = painterResource(id = item.imageRes),
                    contentDescription = stringResource(item.titleRes),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(164.dp)
                )
                if (liked) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFE53955),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.lab_liked_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(item.categoryRes),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(item.readTimeRes),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = stringResource(item.titleRes),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(item.summaryRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FullCardFeedSlide(item: DiningFeedItem, index: Int, total: Int, liked: Boolean) {
    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = item.imageRes),
            contentDescription = stringResource(item.titleRes),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.15f),
                            Color.Black.copy(alpha = 0.05f),
                            Color.Black.copy(alpha = 0.82f)
                        )
                    )
                )
        )
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (liked) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFE53955)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = stringResource(R.string.lab_liked_badge),
                        tint = Color.White,
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .size(16.dp)
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.5f)
            ) {
                Text(
                    text = "$index / $total",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(item.categoryRes),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White.copy(alpha = 0.9f)
            )
            Text(
                text = stringResource(item.titleRes),
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(item.summaryRes),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
