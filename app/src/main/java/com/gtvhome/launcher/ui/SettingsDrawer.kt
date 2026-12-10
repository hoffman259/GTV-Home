package com.gtvhome.launcher.ui

import android.view.KeyEvent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gtvhome.launcher.BuildConfig
import com.gtvhome.launcher.data.LauncherSettings
import com.gtvhome.launcher.data.PreferencesManager
import com.gtvhome.launcher.data.UpdateState
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun SettingsDrawer(
    settings: LauncherSettings,
    overrideServiceActive: Boolean,
    updateState: UpdateState,
    focusTick: Int,
    onDecreaseSize: () -> Unit,
    onIncreaseSize: () -> Unit,
    onToggleTileStyle: () -> Unit,
    onToggleAppLabels: () -> Unit,
    onToggleStreamingOnly: () -> Unit,
    onPrevInterval: () -> Unit,
    onNextInterval: () -> Unit,
    onDecreaseDim: () -> Unit,
    onIncreaseDim: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleCaption: () -> Unit,
    onNextPhoto: () -> Unit,
    onOpenManageApps: () -> Unit,
    onResetOrder: () -> Unit,
    onToggleOverrideLauncher: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenDefaultHome: () -> Unit,
    onUpdateAction: () -> Unit,
    onClose: () -> Unit
) {
    val firstFocusRequester = remember { FocusRequester() }

    LaunchedEffect(focusTick) {
        delay(40)
        runCatching { firstFocusRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.42f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose
            ),
        contentAlignment = Alignment.CenterEnd
    ) {
        Column(
            modifier = Modifier
                .width(420.dp)
                .fillMaxHeight()
                .background(Color(0xEB0B1220))
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.14f)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(horizontal = 24.dp, vertical = 24.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "GTV Home Settings",
                        color = Color.White,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Use ◀ ▶ on sliders • Hold OK on any app for options",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 11.sp
                    )
                }
                DrawerActionChip(
                    icon = Icons.Rounded.Close,
                    onClick = onClose,
                    modifier = Modifier.focusProperties {
                        up = FocusRequester.Cancel
                        left = FocusRequester.Cancel
                        right = FocusRequester.Cancel
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionHeader("APP BUTTONS")

                StepperSettingRow(
                    title = "Button Size",
                    value = "${(settings.buttonScale * 100).roundToInt()}%",
                    onDecrement = onDecreaseSize,
                    onIncrement = onIncreaseSize,
                    modifier = Modifier.focusRequester(firstFocusRequester)
                )

                ToggleSettingRow(
                    title = "Tile Shape",
                    valueText = settings.tileStyle.label,
                    onClick = onToggleTileStyle
                )

                ToggleSettingRow(
                    title = "Show App Names",
                    valueText = if (settings.showAppLabels) "On" else "Off",
                    onClick = onToggleAppLabels
                )

                ToggleSettingRow(
                    title = "Streaming Apps Only",
                    valueText = if (settings.streamingOnly) "On" else "All TV Apps",
                    onClick = onToggleStreamingOnly
                )

                ActionSettingRow(
                    title = "Show / Hide Apps",
                    subtitle = "${settings.hiddenPackages.size} hidden",
                    icon = Icons.AutoMirrored.Rounded.List,
                    onClick = onOpenManageApps
                )

                if (settings.customOrder.isNotEmpty()) {
                    ActionSettingRow(
                        title = "Reset App Order",
                        subtitle = "Restore streaming-first sort",
                        icon = Icons.Rounded.Refresh,
                        onClick = onResetOrder
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                SectionHeader("US NATIONAL PARKS BACKGROUND")

                StepperSettingRow(
                    title = "Photo Switch Speed",
                    value = PreferencesManager.formatInterval(settings.slideshowIntervalSeconds),
                    onDecrement = onPrevInterval,
                    onIncrement = onNextInterval
                )

                StepperSettingRow(
                    title = "Background Dimness",
                    value = "${settings.backgroundDimPercent}%",
                    onDecrement = onDecreaseDim,
                    onIncrement = onIncreaseDim
                )

                ToggleSettingRow(
                    title = "Shuffle Park Photos",
                    valueText = if (settings.shufflePhotos) "On" else "Sequential",
                    onClick = onToggleShuffle
                )

                ToggleSettingRow(
                    title = "Show Park Name",
                    valueText = if (settings.showParkCaption) "On" else "Off",
                    onClick = onToggleCaption
                )

                ActionSettingRow(
                    title = "Next National Park Photo",
                    subtitle = "Switch background immediately",
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    onClick = onNextPhoto
                )

                Spacer(modifier = Modifier.height(8.dp))
                SectionHeader("LAUNCHER")

                val overrideStatus = when {
                    settings.overrideStockLauncher && overrideServiceActive -> "Active"
                    settings.overrideStockLauncher && !overrideServiceActive -> "Enable Service"
                    else -> "Off"
                }
                ToggleSettingRow(
                    title = "Override Stock Launcher",
                    valueText = overrideStatus,
                    onClick = onToggleOverrideLauncher
                )

                if (settings.overrideStockLauncher && !overrideServiceActive) {
                    ActionSettingRow(
                        title = "Enable Accessibility Service",
                        subtitle = "Turn on 'GTV Home Launcher Override' in Android TV Settings",
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        onClick = onOpenAccessibilitySettings
                    )
                }

                ActionSettingRow(
                    title = "Set as Default Home Screen",
                    subtitle = "Open Android TV Home settings",
                    icon = Icons.Rounded.Home,
                    onClick = onOpenDefaultHome
                )

                Spacer(modifier = Modifier.height(8.dp))
                SectionHeader("UPDATES")

                val (updateTitle, updateSubtitle) = when (updateState) {
                    is UpdateState.Idle -> "Check for Updates" to "Current version v${BuildConfig.VERSION_NAME}"
                    is UpdateState.Checking -> "Checking GitHub..." to "Current version v${BuildConfig.VERSION_NAME}"
                    is UpdateState.UpToDate -> "Up to Date" to "v${updateState.currentVersion} is the latest release"
                    is UpdateState.Available -> "Download Update v${updateState.latestVersion}" to "Press OK to download & install on TV"
                    is UpdateState.Downloading -> "Downloading v${updateState.latestVersion}..." to "${updateState.progressPercent}% complete"
                    is UpdateState.ReadyToInstall -> "Install Update v${updateState.latestVersion}" to "Press OK to open installer"
                    is UpdateState.Error -> "Check for Updates" to updateState.message
                }

                ActionSettingRow(
                    title = updateTitle,
                    subtitle = updateSubtitle,
                    icon = Icons.Rounded.Refresh,
                    onClick = onUpdateAction,
                    modifier = Modifier.focusProperties {
                        down = FocusRequester.Cancel
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        color = Color(0xFF38BDF8),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp, start = 4.dp)
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun StepperSettingRow(
    title: String,
    value: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val bgColor by animateColorAsState(
        if (isFocused) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f),
        label = "stepper_bg"
    )
    val borderColor by animateColorAsState(
        if (isFocused) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.08f),
        label = "stepper_border"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(BorderStroke(if (isFocused) 2.dp else 1.dp, borderColor), RoundedCornerShape(12.dp))
            .focusProperties {
                left = FocusRequester.Cancel
                right = FocusRequester.Cancel
            }
            .onPreviewKeyEvent { keyEvent ->
                val native = keyEvent.nativeKeyEvent
                if (native.action == KeyEvent.ACTION_DOWN) {
                    when (native.keyCode) {
                        KeyEvent.KEYCODE_DPAD_LEFT -> {
                            onDecrement()
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            onIncrement()
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
            .focusable(interactionSource = interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onIncrement)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = "Decrease",
                tint = if (isFocused) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.55f),
                modifier = Modifier
                    .size(20.dp)
                    .clickable(onClick = onDecrement)
            )
            Text(
                text = value,
                color = Color(0xFFE0F2FE),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Increase",
                tint = if (isFocused) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.55f),
                modifier = Modifier
                    .size(20.dp)
                    .clickable(onClick = onIncrement)
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun ToggleSettingRow(
    title: String,
    valueText: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val bgColor by animateColorAsState(
        if (isFocused) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f),
        label = "toggle_bg"
    )
    val borderColor by animateColorAsState(
        if (isFocused) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.08f),
        label = "toggle_border"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(BorderStroke(if (isFocused) 2.dp else 1.dp, borderColor), RoundedCornerShape(12.dp))
            .focusProperties {
                left = FocusRequester.Cancel
                right = FocusRequester.Cancel
            }
            .focusable(interactionSource = interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = valueText,
            color = Color(0xFF7DD3FC),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun ActionSettingRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val bgColor by animateColorAsState(
        if (isFocused) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f),
        label = "action_bg"
    )
    val borderColor by animateColorAsState(
        if (isFocused) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.08f),
        label = "action_border"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(BorderStroke(if (isFocused) 2.dp else 1.dp, borderColor), RoundedCornerShape(12.dp))
            .focusProperties {
                left = FocusRequester.Cancel
                right = FocusRequester.Cancel
            }
            .focusable(interactionSource = interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.58f),
                fontSize = 11.sp
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isFocused) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.72f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun DrawerActionChip(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    Box(
        modifier = modifier
            .size(34.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(if (isFocused) Color.White else Color.White.copy(alpha = 0.10f))
            .focusable(interactionSource = interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = "Close",
            tint = if (isFocused) Color(0xFF0F172A) else Color.White,
            modifier = Modifier.size(18.dp)
        )
    }
}
