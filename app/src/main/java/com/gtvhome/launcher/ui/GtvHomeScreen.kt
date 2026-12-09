package com.gtvhome.launcher.ui

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle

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

    // Always intercept Back on the Home launcher: close overlays if open, otherwise stay on Home
    BackHandler(enabled = true) {
        when {
            contextMenuApp != null -> viewModel.closeContextMenu()
            showManageApps -> viewModel.closeManageApps()
            showSettings -> viewModel.closeSettings()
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
            dimPercent = settings.backgroundDimPercent
        )

        // 2. Foreground: Minimal Top Bar + Wrapping, Scrollable Streaming App Grid
        Column(modifier = Modifier.fillMaxSize()) {
            TopBar(
                currentPhoto = currentPhoto,
                showParkCaption = settings.showParkCaption,
                buttonScale = settings.buttonScale,
                onDecreaseSize = viewModel::decreaseButtonSize,
                onIncreaseSize = viewModel::increaseButtonSize,
                onNextPhoto = viewModel::advancePhoto,
                onOpenSettings = viewModel::openSettings
            )

            AppGrid(
                apps = visibleApps,
                buttonScale = settings.buttonScale,
                tileStyle = settings.tileStyle,
                showAppLabels = settings.showAppLabels,
                onAppClick = { app -> viewModel.launchApp(context, app) },
                onAppLongClick = { app -> viewModel.openContextMenu(app) },
                modifier = Modifier.weight(1f)
            )
        }

        // 3. Projectivy-style translucent right-side Settings Drawer
        AnimatedVisibility(
            visible = showSettings,
            enter = fadeIn() + slideInHorizontally(initialOffsetX = { it / 2 }),
            exit = fadeOut() + slideOutHorizontally(targetOffsetX = { it / 2 })
        ) {
            SettingsDrawer(
                settings = settings,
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
                onOpenDefaultHome = { viewModel.openDefaultHomeSettings(context) },
                onClose = viewModel::closeSettings
            )
        }

        // 4. Show / Hide Apps Manager Dialog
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

        // 5. Long-press App Context Menu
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
                    onMoveLeft = { viewModel.moveApp(activeMenuApp.packageName, -1) },
                    onMoveRight = { viewModel.moveApp(activeMenuApp.packageName, +1) },
                    onHide = { viewModel.setAppHidden(activeMenuApp.packageName, true) },
                    onAppInfo = { viewModel.openAppInfo(context, activeMenuApp.packageName) },
                    onDismiss = viewModel::closeContextMenu
                )
            }
        }
    }
}
