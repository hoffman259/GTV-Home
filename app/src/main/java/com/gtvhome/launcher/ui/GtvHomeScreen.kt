package com.gtvhome.launcher.ui

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun GtvHomeScreen(
    viewModel: GtvHomeViewModel
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val visibleApps by viewModel.visibleApps.collectAsStateWithLifecycle()
    val allApps by viewModel.allApps.collectAsStateWithLifecycle()
    val currentPhoto by viewModel.currentPhoto.collectAsStateWithLifecycle()
    val nextPhoto by viewModel.nextPhoto.collectAsStateWithLifecycle()
    val showSettings by viewModel.showSettings.collectAsStateWithLifecycle()
    val showManageApps by viewModel.showManageApps.collectAsStateWithLifecycle()
    val contextMenuApp by viewModel.contextMenuApp.collectAsStateWithLifecycle()
    val activeServiceHub by viewModel.activeServiceHub.collectAsStateWithLifecycle()
    val movingPackageName by viewModel.movingPackageName.collectAsStateWithLifecycle()
    val isViewingPhoto by viewModel.isViewingPhoto.collectAsStateWithLifecycle()
    val lastFocusedPackageName by viewModel.lastFocusedPackageName.collectAsStateWithLifecycle()
    val focusRestoreTick by viewModel.focusRestoreTick.collectAsStateWithLifecycle()
    val settingsFocusTick by viewModel.settingsFocusTick.collectAsStateWithLifecycle()
    val overrideServiceActive by viewModel.overrideServiceActive.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()

    val hasOverlay = showSettings || showManageApps || contextMenuApp != null
    val gridAlpha by animateFloatAsState(
        targetValue = if (isViewingPhoto && !hasOverlay && activeServiceHub == null) 0f else 1f,
        animationSpec = tween(durationMillis = 340),
        label = "grid_photo_view_alpha"
    )

    // Always intercept Back on the Home launcher: close overlays / Service Hub / Photo View, otherwise stay on Home
    BackHandler(enabled = true) {
        when {
            movingPackageName != null -> viewModel.finishMoveMode()
            contextMenuApp != null -> viewModel.closeContextMenu()
            showManageApps -> viewModel.closeManageApps()
            showSettings -> viewModel.closeSettings()
            activeServiceHub != null -> viewModel.closeServiceHub()
            isViewingPhoto -> viewModel.exitPhotoView()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { keyEvent ->
                val native = keyEvent.nativeKeyEvent
                if (native.action == KeyEvent.ACTION_DOWN && native.keyCode == KeyEvent.KEYCODE_MENU) {
                    if (showSettings) viewModel.closeSettings() else viewModel.openSettings()
                    true
                } else {
                    false
                }
            }
    ) {
        // 1. Full-bleed US National Parks crossfading background slideshow
        BackgroundSlideshow(
            currentPhoto = currentPhoto,
            nextPhoto = nextPhoto,
            intervalSeconds = settings.slideshowIntervalSeconds,
            dimPercent = settings.backgroundDimPercent,
            isViewingPhoto = isViewingPhoto && !hasOverlay && activeServiceHub == null
        )

        // 2. Foreground: Either the main GTV Home App Grid OR the focused Streaming Service SeasonSync Hub
        Box(
            modifier = Modifier
                .fillMaxSize()
                .focusProperties {
                    enter = { if (hasOverlay) FocusRequester.Cancel else FocusRequester.Default }
                }
        ) {
            AnimatedContent(
                targetState = activeServiceHub,
                transitionSpec = {
                    fadeIn(animationSpec = tween(260)) togetherWith fadeOut(animationSpec = tween(200))
                },
                label = "home_vs_service_hub"
            ) { hub ->
                if (hub != null) {
                    ServiceHubScreen(
                        hubData = hub,
                        onOpenServiceApp = { viewModel.launchApp(context, hub.app) },
                        onSelectItem = { item -> viewModel.launchSeasonSyncItem(item) }
                    )
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        TopBar(
                            currentPhoto = currentPhoto,
                            showParkCaption = settings.showParkCaption,
                            isViewingPhoto = isViewingPhoto && !hasOverlay,
                            onPhotoFocusChanged = viewModel::setViewingPhoto,
                            onExitPhotoView = viewModel::exitPhotoView,
                            onNextPhoto = viewModel::advancePhoto,
                            onOpenSettings = viewModel::openSettings
                        )

                        AppGrid(
                            apps = visibleApps,
                            buttonScale = settings.buttonScale,
                            tileStyle = settings.tileStyle,
                            showAppLabels = settings.showAppLabels,
                            movingPackageName = movingPackageName,
                            lastFocusedPackageName = lastFocusedPackageName,
                            focusRestoreTick = focusRestoreTick,
                            onAppFocused = viewModel::onAppFocused,
                            onAppClick = { app -> viewModel.onAppTileClicked(context, app) },
                            onAppLongClick = { app -> viewModel.openContextMenu(app) },
                            onMoveApp = viewModel::moveApp,
                            onFinishMoveMode = viewModel::finishMoveMode,
                            modifier = Modifier
                                .weight(1f)
                                .alpha(gridAlpha)
                        )
                    }
                }
            }
        }

        // 3. Floating hint pill when actively moving a tile with the D-pad
        val movingAppLabel = visibleApps.firstOrNull { it.packageName == movingPackageName }?.label
        AnimatedVisibility(
            visible = movingPackageName != null && movingAppLabel != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 26.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xE60F172A))
                    .border(1.5.dp, Color(0xFF38BDF8), RoundedCornerShape(24.dp))
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "Moving ${movingAppLabel.orEmpty()}  •  Use ◀ ▶ ▲ ▼ to position  •  Press OK or Back when done",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // 4. Projectivy-style translucent right-side Settings Drawer
        AnimatedVisibility(
            visible = showSettings,
            enter = fadeIn() + slideInHorizontally(initialOffsetX = { it / 2 }),
            exit = fadeOut() + slideOutHorizontally(targetOffsetX = { it / 2 })
        ) {
            SettingsDrawer(
                settings = settings,
                overrideServiceActive = overrideServiceActive,
                updateState = updateState,
                focusTick = settingsFocusTick,
                onDecreaseSize = viewModel::decreaseButtonSize,
                onIncreaseSize = viewModel::increaseButtonSize,
                onToggleTileStyle = viewModel::toggleTileStyle,
                onToggleAppLabels = { viewModel.setShowAppLabels(!settings.showAppLabels) },
                onToggleStreamingOnly = { viewModel.setStreamingOnly(!settings.streamingOnly) },
                onPrevInterval = viewModel::previousSlideshowInterval,
                onNextInterval = viewModel::nextSlideshowInterval,
                onDecreaseDim = viewModel::decreaseDimness,
                onIncreaseDim = viewModel::increaseDimness,
                onToggleShuffle = { viewModel.setShufflePhotos(!settings.shufflePhotos) },
                onToggleCaption = { viewModel.setShowParkCaption(!settings.showParkCaption) },
                onNextPhoto = viewModel::advancePhoto,
                onOpenManageApps = viewModel::openManageApps,
                onResetOrder = viewModel::resetAppOrder,
                onToggleOverrideLauncher = { viewModel.toggleOverrideStockLauncher(context) },
                onOpenAccessibilitySettings = { viewModel.openAccessibilitySettings(context) },
                onOpenDefaultHome = { viewModel.openDefaultHomeSettings(context) },
                onUpdateAction = viewModel::handleUpdateAction,
                onClose = viewModel::closeSettings
            )
        }

        // 5. Show / Hide Apps Manager Dialog
        AnimatedVisibility(
            visible = showManageApps,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            ManageAppsDialog(
                allApps = allApps,
                hiddenPackages = settings.hiddenPackages,
                onToggleHidden = viewModel::setAppHidden,
                onDismiss = viewModel::closeManageApps
            )
        }

        // 6. Long-press App Context Menu
        val activeMenuApp = contextMenuApp
        AnimatedVisibility(
            visible = activeMenuApp != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            if (activeMenuApp != null) {
                AppContextDialog(
                    app = activeMenuApp,
                    onOpen = { viewModel.launchApp(context, activeMenuApp) },
                    onStartMove = { viewModel.startMoveMode(activeMenuApp.packageName) },
                    onHide = { viewModel.setAppHidden(activeMenuApp.packageName, true) },
                    onAppInfo = { viewModel.openAppInfo(context, activeMenuApp.packageName) },
                    onDismiss = viewModel::closeContextMenu
                )
            }
        }
    }
}
