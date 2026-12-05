package com.rdndds.blackscreen.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.zIndex
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Brightness2
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.viewinterop.AndroidView
import com.rdndds.blackscreen.service.AnimatedOverlayClockView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rdndds.blackscreen.data.BlackScreenSettings
import com.rdndds.blackscreen.data.ClockStyle
import com.rdndds.blackscreen.data.FloatingButtonSize
import com.rdndds.blackscreen.data.LongPressAction
import com.rdndds.blackscreen.data.PanelType
import com.rdndds.blackscreen.data.ScreenMode
import com.rdndds.blackscreen.data.UnlockMode
import com.rdndds.blackscreen.shizuku.ShizukuStatus
import com.rdndds.blackscreen.ui.theme.EmphasizedType
import com.rdndds.blackscreen.ui.theme.ExpressiveMotion
import com.rdndds.blackscreen.ui.theme.ExpressiveShapes
import java.util.Locale
import kotlin.math.roundToInt

private enum class AppTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    CUSTOMIZE("Customize", Icons.Rounded.Tune),
}

@Composable
fun BlackScreenApp(
    viewModel: BlackScreenViewModel,
    onRequestOverlayPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = uiState.settings
    var selectedTab by rememberSaveable { mutableStateOf(AppTab.HOME) }

    val homeListState = rememberLazyListState()
    val customizeListState = rememberLazyListState()
    val isHome = selectedTab == AppTab.HOME
    val homeAlpha = animateFloatAsState(
        targetValue = if (isHome) 1f else 0f,
        animationSpec = ExpressiveMotion.defaultEffects(),
        label = "homeAlpha",
    )
    val customizeAlpha = animateFloatAsState(
        targetValue = if (!isHome) 1f else 0f,
        animationSpec = ExpressiveMotion.defaultEffects(),
        label = "customizeAlpha",
    )
    val homeScale = animateFloatAsState(
        targetValue = if (isHome) 1f else 0.96f,
        animationSpec = ExpressiveMotion.defaultSpatial(),
        label = "homeScale",
    )
    val customizeScale = animateFloatAsState(
        targetValue = if (!isHome) 1f else 0.96f,
        animationSpec = ExpressiveMotion.defaultSpatial(),
        label = "customizeScale",
    )

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                AppTab.entries.forEach { tab ->
                    val isSelected = selectedTab == tab
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { selectedTab = tab },
                        icon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                            )
                        },
                        label = {
                            Text(
                                text = tab.label,
                                style = if (isSelected) {
                                    EmphasizedType.labelMedium
                                } else {
                                    MaterialTheme.typography.labelMedium
                                },
                            )
                        },
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            LazyColumn(
                state = homeListState,
                userScrollEnabled = isHome,
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(if (isHome) 1f else 0f)
                    .then(if (!isHome) Modifier.clearAndSetSemantics { } else Modifier)
                    .graphicsLayer {
                        val a = homeAlpha.value
                        alpha = a
                        val s = homeScale.value
                        scaleX = s
                        scaleY = s
                    },
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "header") {
                    ExpressiveHeader(
                        isRunning = settings.serviceEnabled,
                        isBlackScreenActive = settings.isBlackScreenActive,
                    )
                }

                if (!uiState.hasOverlayPermission) {
                    item(key = "permission") {
                        OverlayPermissionBanner(onGrantClick = onRequestOverlayPermission)
                    }
                }

                item(key = "hero") {
                    HeroControlDeck(
                        isRunning = settings.serviceEnabled,
                        hasPermission = uiState.hasOverlayPermission,
                        onToggleService = {
                            if (uiState.hasOverlayPermission) {
                                viewModel.toggleService()
                            } else {
                                onRequestOverlayPermission()
                            }
                        },
                        onBlackOutNow = {
                            if (uiState.hasOverlayPermission) {
                                viewModel.activateBlackScreenNow()
                            } else {
                                onRequestOverlayPermission()
                            }
                        },
                    )
                }

                item(key = "stats") {
                    EnergyStatsBento(
                        savedMah = settings.totalSavedMah,
                        savedMinutes = settings.totalSavedMinutes,
                        panelType = settings.panelType,
                        onReset = viewModel::resetStats,
                    )
                }

                item(key = "screen_mode") {
                    ScreenModeCard(
                        screenMode = settings.screenMode,
                        dimOpacity = settings.dimOpacity,
                        shizukuStatus = uiState.shizukuStatus,
                        onSelectMode = viewModel::setScreenMode,
                        onDimOpacityChange = viewModel::setDimOpacity,
                        onRequestShizuku = viewModel::requestShizukuPermission,
                        onOpenShizuku = viewModel::openShizukuManager,
                    )
                }

                item(key = "footer_home") {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            LazyColumn(
                state = customizeListState,
                userScrollEnabled = !isHome,
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(if (!isHome) 1f else 0f)
                    .then(if (isHome) Modifier.clearAndSetSemantics { } else Modifier)
                    .graphicsLayer {
                        val a = customizeAlpha.value
                        alpha = a
                        val s = customizeScale.value
                        scaleX = s
                        scaleY = s
                    },
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "customize_header") {
                    Text(
                        text = "Customize",
                        style = EmphasizedType.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }

                item(key = "aod_studio") {
                    AlwaysOnStudioCard(
                        settings = settings,
                        isPreviewVisible = !isHome,
                        onToggleAod = viewModel::setAodEnabled,
                        onToggleClock = viewModel::setShowClock,
                        onToggleDate = viewModel::setShowDate,
                        onToggleBattery = viewModel::setShowBattery,
                        onToggleBurnInProtection = viewModel::setBurnInProtection,
                        onSelectClockStyle = viewModel::setClockStyle,
                    )
                }

                item(key = "floating_controls") {
                    FloatingControlCard(
                        settings = settings,
                        onSelectButtonSize = viewModel::setFloatingButtonSize,
                        onSelectLongPress = viewModel::setLongPressAction,
                        onSelectUnlockMode = viewModel::setUnlockMode,
                        onSelectPanelType = viewModel::setPanelType,
                        onToggleSnap = viewModel::setSnapToEdge,
                        onToggleAutoStart = viewModel::setAutoStartOnBoot,
                    )
                }

                item(key = "footer_customize") {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun ExpressiveHeader(
    isRunning: Boolean,
    isBlackScreenActive: Boolean,
) {
    val pillColor by animateColorAsState(
        targetValue = when {
            isBlackScreenActive -> MaterialTheme.colorScheme.tertiaryContainer
            isRunning -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = ExpressiveMotion.defaultEffects(),
        label = "statusPillColor",
    )
    val pillContentColor by animateColorAsState(
        targetValue = when {
            isBlackScreenActive -> MaterialTheme.colorScheme.onTertiaryContainer
            isRunning -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = ExpressiveMotion.defaultEffects(),
        label = "statusPillContentColor",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Black Screen",
            style = EmphasizedType.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Surface(
            color = pillColor,
            contentColor = pillContentColor,
            shape = CircleShape,
            modifier = Modifier.animateContentSize(
                animationSpec = ExpressiveMotion.intSizeDefaultSpatial()
            ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(pillContentColor)
                )
                Text(
                    text = when {
                        isBlackScreenActive -> "Blacked Out"
                        isRunning -> "Ready"
                        else -> "Standby"
                    },
                    style = EmphasizedType.labelMedium,
                )
            }
        }
    }
}

@Composable
private fun OverlayPermissionBanner(onGrantClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        shape = ExpressiveShapes.ExtraLarge,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Layers,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Overlay Permission Needed",
                        style = EmphasizedType.titleMedium,
                    )
                    Text(
                        text = "Allow drawing over other apps so the black screen and floating button can appear above videos.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Button(
                onClick = onGrantClick,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Grant Overlay Access",
                    style = EmphasizedType.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun HeroControlDeck(
    isRunning: Boolean,
    hasPermission: Boolean,
    onToggleService: () -> Unit,
    onBlackOutNow: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    // Deferred reads: keep State<T> intact and read inside graphicsLayer / drawBehind
    val heroCorner = animateDpAsState(
        targetValue = if (isRunning) 48.dp else 24.dp,
        animationSpec = ExpressiveMotion.dpFastSpatial(),
        label = "heroCorner",
    )
    val pressScale = animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = ExpressiveMotion.fastSpatial(),
        label = "heroScale",
    )

    // Effects spring (no overshoot) for colors
    val heroContainerColor = animateColorAsState(
        targetValue = if (isRunning) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        animationSpec = ExpressiveMotion.defaultEffects(),
        label = "heroContainerColor",
    )
    val heroContentColor by animateColorAsState(
        targetValue = if (isRunning) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = ExpressiveMotion.defaultEffects(),
        label = "heroContentColor",
    )

    // Outer container: 32dp radius, 16dp padding -> inner optical radius = 16dp+
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = ExpressiveShapes.ExtraLargeIncreased,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val s = pressScale.value
                        scaleX = s
                        scaleY = s
                    }
                    .drawBehind {
                        val r = heroCorner.value.toPx()
                        drawRoundRect(
                            color = heroContainerColor.value,
                            cornerRadius = CornerRadius(r, r),
                        )
                    }
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onToggleService,
                    )
                    .padding(horizontal = 24.dp, vertical = 26.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = if (isRunning) "Active" else "Start",
                            style = EmphasizedType.headlineSmall,
                            color = heroContentColor,
                        )
                        Text(
                            text = when {
                                !hasPermission -> "Permission required"
                                isRunning -> "Tap to stop"
                                else -> "Show floating lock"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = heroContentColor.copy(alpha = 0.82f),
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(heroContentColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PowerSettingsNew,
                            contentDescription = null,
                            tint = heroContentColor,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }
            }

            FilledTonalButton(
                onClick = onBlackOutNow,
                shape = ExpressiveShapes.Large,
                contentPadding = PaddingValues(vertical = 16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DarkMode,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Black Out Screen Now",
                    style = EmphasizedType.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun EnergyStatsBento(
    savedMah: Float,
    savedMinutes: Float,
    panelType: PanelType,
    onReset: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            shape = ExpressiveShapes.ExtraLarge,
            modifier = Modifier.weight(1f),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                    if (savedMah > 0f) {
                        IconButton(
                            onClick = onReset,
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Reset stats",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                Text(
                    text = String.format(Locale.getDefault(), "%.1f", savedMah),
                    style = EmphasizedType.displaySmall,
                )
                Text(
                    text = "mAh saved (${panelType.name})",
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = ExpressiveShapes.ExtraLarge,
            modifier = Modifier.weight(1f),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = String.format(Locale.getDefault(), "%.0f", savedMinutes),
                    style = EmphasizedType.displaySmall,
                )
                Text(
                    text = "minutes blacked out",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ScreenModeCard(
    screenMode: ScreenMode,
    dimOpacity: Float,
    shizukuStatus: ShizukuStatus,
    onSelectMode: (ScreenMode) -> Unit,
    onDimOpacityChange: (Float) -> Unit,
    onRequestShizuku: () -> Unit,
    onOpenShizuku: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = ExpressiveShapes.ExtraLarge,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .padding(18.dp)
                .animateContentSize(animationSpec = ExpressiveMotion.intSizeDefaultSpatial()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SectionHeader(
                icon = Icons.Rounded.Brightness2,
                title = "Screen Mode",
                tooltip = "Pure Black turns off OLED pixels. Hardware Off uses Shizuku to turn off physical LCD/OLED backlight.",
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ExpressiveChoicePill(
                    label = "Pure Black",
                    selected = screenMode == ScreenMode.PURE_BLACK,
                    onClick = { onSelectMode(ScreenMode.PURE_BLACK) },
                    modifier = Modifier.weight(1f),
                )
                ExpressiveChoicePill(
                    label = "Dim",
                    selected = screenMode == ScreenMode.DIM_MODE,
                    onClick = { onSelectMode(ScreenMode.DIM_MODE) },
                    modifier = Modifier.weight(1f),
                )
                ExpressiveChoicePill(
                    label = "Hardware",
                    selected = screenMode == ScreenMode.HARDWARE_OFF,
                    onClick = {
                        onSelectMode(ScreenMode.HARDWARE_OFF)
                        if (shizukuStatus == ShizukuStatus.PERMISSION_REQUIRED) {
                            onRequestShizuku()
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            AnimatedVisibility(
                visible = screenMode == ScreenMode.HARDWARE_OFF,
                enter = expandVertically(animationSpec = ExpressiveMotion.intSizeDefaultSpatial()) +
                    fadeIn(animationSpec = ExpressiveMotion.defaultEffects()),
                exit = shrinkVertically(animationSpec = ExpressiveMotion.intSizeDefaultSpatial()) +
                    fadeOut(animationSpec = ExpressiveMotion.fastEffects()),
            ) {
                Surface(
                    color = when (shizukuStatus) {
                        ShizukuStatus.READY -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.tertiaryContainer
                    },
                    contentColor = when (shizukuStatus) {
                        ShizukuStatus.READY -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onTertiaryContainer
                    },
                    shape = ExpressiveShapes.Large,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = when (shizukuStatus) {
                                    ShizukuStatus.READY -> "Shizuku Ready"
                                    ShizukuStatus.PERMISSION_REQUIRED -> "Shizuku Permission Needed"
                                    ShizukuStatus.NOT_RUNNING -> "Shizuku Not Running"
                                },
                                style = EmphasizedType.labelLarge,
                            )
                            InfoTooltipIcon(
                                text = "Turns off display backlight like scrcpy -S. Press Power button if touch is disabled.",
                            )
                        }
                        if (shizukuStatus == ShizukuStatus.PERMISSION_REQUIRED) {
                            Button(
                                onClick = onRequestShizuku,
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "Grant Shizuku",
                                    style = EmphasizedType.labelLarge,
                                )
                            }
                        } else if (shizukuStatus == ShizukuStatus.NOT_RUNNING) {
                            Button(
                                onClick = onOpenShizuku,
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "Open Shizuku",
                                    style = EmphasizedType.labelLarge,
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = screenMode == ScreenMode.DIM_MODE,
                enter = expandVertically(animationSpec = ExpressiveMotion.intSizeDefaultSpatial()) +
                    fadeIn(animationSpec = ExpressiveMotion.defaultEffects()),
                exit = shrinkVertically(animationSpec = ExpressiveMotion.intSizeDefaultSpatial()) +
                    fadeOut(animationSpec = ExpressiveMotion.fastEffects()),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Dimness Intensity",
                            style = EmphasizedType.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${(dimOpacity * 100).roundToInt()}%",
                            style = EmphasizedType.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Slider(
                        value = dimOpacity,
                        onValueChange = onDimOpacityChange,
                        valueRange = 0.35f..0.95f,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlwaysOnStudioCard(
    settings: BlackScreenSettings,
    isPreviewVisible: Boolean,
    onToggleAod: (Boolean) -> Unit,
    onToggleClock: (Boolean) -> Unit,
    onToggleDate: (Boolean) -> Unit,
    onToggleBattery: (Boolean) -> Unit,
    onToggleBurnInProtection: (Boolean) -> Unit,
    onSelectClockStyle: (ClockStyle) -> Unit,
) {
    val isHardwareOff = settings.screenMode == ScreenMode.HARDWARE_OFF
    val effectiveAodEnabled = settings.aodEnabled && !isHardwareOff

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = ExpressiveShapes.ExtraLargeIncreased,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .animateContentSize(animationSpec = ExpressiveMotion.intSizeDefaultSpatial()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    SectionHeader(
                        icon = Icons.Rounded.Schedule,
                        title = "Always-On Display",
                        tooltip = "Swipe preview to switch clock styles. Disabled in Hardware Off mode.",
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = effectiveAodEnabled,
                    enabled = !isHardwareOff,
                    onCheckedChange = onToggleAod,
                )
            }

            // Live miniature OLED preview — swipe left/right to switch clock styles
            val styles = ClockStyle.entries
            val pagerState = rememberPagerState(
                initialPage = settings.clockStyle.ordinal.coerceIn(0, styles.lastIndex),
                pageCount = { styles.size },
            )

            LaunchedEffect(pagerState.settledPage) {
                val target = styles[pagerState.settledPage]
                if (target != settings.clockStyle) {
                    onSelectClockStyle(target)
                }
            }

            LaunchedEffect(settings.clockStyle) {
                val targetIndex = settings.clockStyle.ordinal.coerceIn(0, styles.lastIndex)
                if (pagerState.currentPage != targetIndex) {
                    pagerState.scrollToPage(targetIndex)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(312.dp)
                    .clip(ExpressiveShapes.Large)
                    .background(
                        if (settings.screenMode == ScreenMode.PURE_BLACK) {
                            Color.Black
                        } else {
                            Color.Black.copy(alpha = settings.dimOpacity)
                        }
                    )
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = ExpressiveShapes.Large,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (!effectiveAodEnabled) {
                    Text(
                        text = if (isHardwareOff) "Hardware Off — Panel Powered Off" else "Pure Blank",
                        color = Color.White.copy(alpha = 0.28f),
                        style = MaterialTheme.typography.labelMedium,
                    )
                } else {
                    HorizontalPager(
                        state = pagerState,
                        userScrollEnabled = settings.showClock,
                        modifier = Modifier.fillMaxSize(),
                    ) { page ->
                        val style = styles[page]
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = 26.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                AnimatedVisibility(
                                    visible = settings.showClock,
                                    enter = scaleIn(animationSpec = ExpressiveMotion.fastSpatial()) +
                                        fadeIn(animationSpec = ExpressiveMotion.defaultEffects()),
                                    exit = scaleOut(animationSpec = ExpressiveMotion.fastSpatial()) +
                                        fadeOut(animationSpec = ExpressiveMotion.fastEffects()),
                                ) {
                                    ClockPreviewText(
                                        style = style,
                                        animate = isPreviewVisible && pagerState.currentPage == page,
                                    )
                                }

                                AnimatedVisibility(
                                    visible = settings.showDate,
                                    enter = fadeIn(animationSpec = ExpressiveMotion.defaultEffects()),
                                    exit = fadeOut(animationSpec = ExpressiveMotion.fastEffects()),
                                ) {
                                    Text(
                                        text = "Sat, Dec 5",
                                        color = Color.White.copy(alpha = 0.56f),
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }

                                AnimatedVisibility(
                                    visible = settings.showBattery,
                                    enter = fadeIn(animationSpec = ExpressiveMotion.defaultEffects()),
                                    exit = fadeOut(animationSpec = ExpressiveMotion.fastEffects()),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(top = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.BatteryChargingFull,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "84% battery",
                                            color = MaterialTheme.colorScheme.primary,
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bottom spring-animated dot indicator
                    if (settings.showClock) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            styles.indices.forEach { index ->
                                val isActive = pagerState.currentPage == index
                                val dotWidth by animateDpAsState(
                                    targetValue = if (isActive) 18.dp else 6.dp,
                                    animationSpec = ExpressiveMotion.dpFastSpatial(),
                                    label = "dotWidth",
                                )
                                Box(
                                    modifier = Modifier
                                        .height(6.dp)
                                        .width(dotWidth)
                                        .clip(CircleShape)
                                        .background(
                                            if (isActive) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                Color.White.copy(alpha = 0.28f)
                                            }
                                        )
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = effectiveAodEnabled,
                enter = expandVertically(animationSpec = ExpressiveMotion.intSizeDefaultSpatial()) +
                    fadeIn(animationSpec = ExpressiveMotion.defaultEffects()),
                exit = shrinkVertically(animationSpec = ExpressiveMotion.intSizeDefaultSpatial()) +
                    fadeOut(animationSpec = ExpressiveMotion.fastEffects()),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ExpressiveChoicePill(
                            label = "Clock",
                            selected = settings.showClock,
                            onClick = { onToggleClock(!settings.showClock) },
                            modifier = Modifier.weight(1f),
                        )
                        ExpressiveChoicePill(
                            label = "Date",
                            selected = settings.showDate,
                            onClick = { onToggleDate(!settings.showDate) },
                            modifier = Modifier.weight(1f),
                        )
                        ExpressiveChoicePill(
                            label = "Battery",
                            selected = settings.showBattery,
                            onClick = { onToggleBattery(!settings.showBattery) },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    ExpressiveSwitchRow(
                        icon = Icons.Rounded.Bolt,
                        title = "Burn-in Protection",
                        tooltip = "Gently shifts AOD position every minute to protect OLED pixels.",
                        checked = settings.burnInProtection,
                        onCheckedChange = onToggleBurnInProtection,
                    )
                }
            }
        }
    }
}

@Composable
private fun ClockPreviewText(
    style: ClockStyle,
    animate: Boolean,
) {
    if (style == ClockStyle.BOLD_STACK) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "12",
                color = Color(0xF2FFFFFF),
                fontSize = 54.sp,
                lineHeight = 44.sp,
                letterSpacing = (-2).sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.graphicsLayer { translationX = -4f },
            )
            Text(
                text = "30",
                color = Color(0x88FFFFFF),
                fontSize = 54.sp,
                lineHeight = 44.sp,
                letterSpacing = (-2).sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.graphicsLayer { translationX = 4f },
            )
        }
    } else {
        AndroidView(
            factory = { ctx ->
                AnimatedOverlayClockView(ctx, style).apply {
                    setAnimating(animate)
                }
            },
            update = { view ->
                view.setAnimating(animate)
            },
        )
    }
}

@Composable
private fun FloatingControlCard(
    settings: BlackScreenSettings,
    onSelectButtonSize: (FloatingButtonSize) -> Unit,
    onSelectLongPress: (LongPressAction) -> Unit,
    onSelectUnlockMode: (UnlockMode) -> Unit,
    onSelectPanelType: (PanelType) -> Unit,
    onToggleSnap: (Boolean) -> Unit,
    onToggleAutoStart: (Boolean) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = ExpressiveShapes.ExtraLarge,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SectionHeader(
                icon = Icons.Rounded.Tune,
                title = "Controls",
            )

            // Floating Button Size
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Floating Button Size",
                    style = EmphasizedType.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FloatingButtonSize.entries.forEach { size ->
                        ExpressiveChoicePill(
                            label = size.name.lowercase().replaceFirstChar { it.uppercase() },
                            selected = settings.floatingButtonSize == size,
                            onClick = { onSelectButtonSize(size) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Unlock Gesture
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Unlock Gesture",
                    style = EmphasizedType.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ExpressiveChoicePill(
                        label = "Tap to Reveal",
                        selected = settings.unlockMode == UnlockMode.TAP_TO_REVEAL,
                        onClick = { onSelectUnlockMode(UnlockMode.TAP_TO_REVEAL) },
                        modifier = Modifier.weight(1f),
                    )
                    ExpressiveChoicePill(
                        label = "Double Tap",
                        selected = settings.unlockMode == UnlockMode.DOUBLE_TAP,
                        onClick = { onSelectUnlockMode(UnlockMode.DOUBLE_TAP) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Long-press action
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Floating Button Long-Press",
                    style = EmphasizedType.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ExpressiveChoicePill(
                        label = "Open App",
                        selected = settings.longPressAction == LongPressAction.OPEN_APP,
                        onClick = { onSelectLongPress(LongPressAction.OPEN_APP) },
                        modifier = Modifier.weight(1f),
                    )
                    ExpressiveChoicePill(
                        label = "Stop",
                        selected = settings.longPressAction == LongPressAction.STOP_SERVICE,
                        onClick = { onSelectLongPress(LongPressAction.STOP_SERVICE) },
                        modifier = Modifier.weight(1f),
                    )
                    ExpressiveChoicePill(
                        label = "None",
                        selected = settings.longPressAction == LongPressAction.NONE,
                        onClick = { onSelectLongPress(LongPressAction.NONE) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Panel type for mAh estimation
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Display Panel (for mAh estimate)",
                    style = EmphasizedType.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ExpressiveChoicePill(
                        label = "AMOLED / OLED",
                        selected = settings.panelType == PanelType.AMOLED,
                        onClick = { onSelectPanelType(PanelType.AMOLED) },
                        modifier = Modifier.weight(1f),
                    )
                    ExpressiveChoicePill(
                        label = "LCD",
                        selected = settings.panelType == PanelType.LCD,
                        onClick = { onSelectPanelType(PanelType.LCD) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            ExpressiveSwitchRow(
                icon = Icons.Rounded.TouchApp,
                title = "Snap to Edge",
                checked = settings.snapToEdge,
                onCheckedChange = onToggleSnap,
            )

            ExpressiveSwitchRow(
                icon = Icons.Rounded.Lock,
                title = "Auto-Start on Boot",
                checked = settings.autoStartOnBoot,
                onCheckedChange = onToggleAutoStart,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InfoTooltipIcon(text: String) {
    val tooltipState = rememberTooltipState(isPersistent = true)
    val scope = rememberCoroutineScope()
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(
            spacingBetweenTooltipAndAnchor = 8.dp,
        ),
        tooltip = {
            PlainTooltip(
                shape = ExpressiveShapes.Large,
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                shadowElevation = 6.dp,
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                )
            }
        },
        state = tooltipState,
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .clickable {
                    scope.launch {
                        if (tooltipState.isVisible) {
                            tooltipState.dismiss()
                        } else {
                            tooltipState.show()
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                contentDescription = "Info",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

@Composable
private fun SectionHeader(
    icon: ImageVector,
    title: String,
    tooltip: String? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(ExpressiveShapes.Medium)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            text = title,
            style = EmphasizedType.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (tooltip != null) {
            InfoTooltipIcon(text = tooltip)
        }
    }
}

@Composable
private fun ExpressiveChoicePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Deferred reads: animate corner morph and background in draw phase (0 recompositions/frame)
    val cornerRadius = animateDpAsState(
        targetValue = if (selected) 24.dp else 12.dp,
        animationSpec = ExpressiveMotion.dpFastSpatial(),
        label = "choiceCorner",
    )
    val containerColor = animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        animationSpec = ExpressiveMotion.fastEffects(),
        label = "choiceBg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = ExpressiveMotion.fastEffects(),
        label = "choiceFg",
    )

    Box(
        modifier = modifier
            .drawBehind {
                val r = cornerRadius.value.toPx()
                drawRoundRect(
                    color = containerColor.value,
                    cornerRadius = CornerRadius(r, r),
                )
            }
            .clip(ExpressiveShapes.Large)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = if (selected) EmphasizedType.labelLarge else MaterialTheme.typography.labelLarge,
            color = contentColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

@Composable
private fun ExpressiveSwitchRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tooltip: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ExpressiveShapes.Large)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = title,
            style = EmphasizedType.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (tooltip != null) {
            InfoTooltipIcon(text = tooltip)
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
        )
    }
}
