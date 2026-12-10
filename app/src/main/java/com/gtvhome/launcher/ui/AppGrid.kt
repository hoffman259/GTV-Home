package com.gtvhome.launcher.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.view.KeyEvent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.gtvhome.launcher.data.AppInfo
import com.gtvhome.launcher.data.TileStyle
import kotlinx.coroutines.delay

@Composable
fun AppGrid(
    apps: List<AppInfo>,
    buttonScale: Float,
    tileStyle: TileStyle,
    showAppLabels: Boolean,
    movingPackageName: String?,
    lastFocusedPackageName: String?,
    focusRestoreTick: Int,
    onAppFocused: (String) -> Unit,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onMoveApp: (String, Int) -> Unit,
    onFinishMoveMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (apps.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No apps to display.\nOpen Settings to show apps or disable Streaming Only.",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 18.sp,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val gridState = rememberLazyGridState()
    val focusRequesters = remember { mutableMapOf<String, FocusRequester>() }

    // Restore focus to the last focused/launched app (or first app on initial cold launch)
    LaunchedEffect(focusRestoreTick, apps.isNotEmpty()) {
        val targetPkg = movingPackageName
            ?: lastFocusedPackageName?.takeIf { pkg -> apps.any { it.packageName == pkg } }
            ?: apps.firstOrNull()?.packageName
            ?: return@LaunchedEffect

        val targetIndex = apps.indexOfFirst { it.packageName == targetPkg }
        if (targetIndex >= 0) {
            gridState.animateScrollToItem(targetIndex)
            delay(40)
            runCatching { focusRequesters[targetPkg]?.requestFocus() }
        }
    }

    // Keep focus locked onto the moving tile as it changes position in the grid
    val movingIndex = remember(apps, movingPackageName) {
        if (movingPackageName == null) -1 else apps.indexOfFirst { it.packageName == movingPackageName }
    }
    LaunchedEffect(movingPackageName, movingIndex) {
        if (movingPackageName != null && movingIndex >= 0) {
            gridState.animateScrollToItem(movingIndex)
            delay(30)
            runCatching { focusRequesters[movingPackageName]?.requestFocus() }
        }
    }

    // Strictly linear proportional tile sizing: e.g. 100%=180dp, 90%=162dp, 80%=144dp, 70%=126dp
    val baseTileWidth = when (tileStyle) {
        TileStyle.BANNER -> 180.dp
        TileStyle.SQUARE -> 132.dp
    }
    val exactTileWidth = baseTileWidth * buttonScale
    val spacing = 16.dp
    val horizontalMargin = 44.dp

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val usableWidth = (maxWidth - horizontalMargin * 2).coerceAtLeast(exactTileWidth)
        val columnsCount = ((usableWidth + spacing) / (exactTileWidth + spacing))
            .toInt()
            .coerceAtLeast(1)
        val gridWidth = (exactTileWidth * columnsCount + spacing * (columnsCount - 1))
            .coerceAtMost(usableWidth)

        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(columnsCount),
            modifier = Modifier
                .width(gridWidth)
                .fillMaxHeight(),
            contentPadding = PaddingValues(
                top = 12.dp,
                bottom = 52.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalArrangement = Arrangement.spacedBy(spacing + 4.dp)
        ) {
            itemsIndexed(
                items = apps,
                key = { _, app -> app.packageName }
            ) { _, app ->
                val requester = focusRequesters.getOrPut(app.packageName) { FocusRequester() }
                val isMoving = movingPackageName == app.packageName

                AppTile(
                    app = app,
                    tileStyle = tileStyle,
                    buttonScale = buttonScale,
                    showLabel = showAppLabels,
                    isMoving = isMoving,
                    columnsCount = columnsCount,
                    onFocused = { onAppFocused(app.packageName) },
                    onClick = {
                        if (isMoving) onFinishMoveMode() else onAppClick(app)
                    },
                    onLongClick = { onAppLongClick(app) },
                    onMoveBy = { delta -> onMoveApp(app.packageName, delta) },
                    onFinishMoveMode = onFinishMoveMode,
                    modifier = Modifier.focusRequester(requester)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppTile(
    app: AppInfo,
    tileStyle: TileStyle,
    buttonScale: Float,
    showLabel: Boolean,
    isMoving: Boolean,
    columnsCount: Int,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMoveBy: (Int) -> Unit,
    onFinishMoveMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val focusScale by animateFloatAsState(
        targetValue = when {
            isMoving -> 1.11f
            isFocused -> 1.08f
            else -> 1.0f
        },
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "tile_focus_scale"
    )
    val elevation by animateDpAsState(
        targetValue = if (isFocused || isMoving) 20.dp else 4.dp,
        label = "tile_elevation"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isMoving -> Color(0xFF38BDF8)
            isFocused -> Color.White
            else -> Color.White.copy(alpha = 0.16f)
        },
        label = "tile_border"
    )

    val cornerRadius = (14.dp * buttonScale).coerceIn(10.dp, 20.dp)
    val shape = RoundedCornerShape(cornerRadius)
    val aspectRatio = when (tileStyle) {
        TileStyle.BANNER -> 16f / 9f
        TileStyle.SQUARE -> 1f
    }

    val bannerBitmap = remember(app.packageName, app.banner) {
        app.banner?.toSafeImageBitmap(width = 480, height = 270)
    }
    val iconBitmap = remember(app.packageName, app.icon) {
        app.icon?.toSafeImageBitmap(width = 256, height = 256)
    }

    Column(
        modifier = modifier
            .zIndex(if (isFocused || isMoving) 10f else 0f)
            .scale(focusScale)
            .onFocusChanged { state ->
                if (state.isFocused) onFocused()
            }
            .onPreviewKeyEvent { keyEvent ->
                val native = keyEvent.nativeKeyEvent
                if (isMoving && native.action == KeyEvent.ACTION_DOWN) {
                    when (native.keyCode) {
                        KeyEvent.KEYCODE_DPAD_LEFT -> {
                            onMoveBy(-1)
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            onMoveBy(+1)
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_UP -> {
                            onMoveBy(-columnsCount)
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_DOWN -> {
                            onMoveBy(+columnsCount)
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_CENTER,
                        KeyEvent.KEYCODE_ENTER,
                        KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                            onFinishMoveMode()
                            true
                        }
                        else -> false
                    }
                } else {
                    val isSelectKey = native.keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                        native.keyCode == KeyEvent.KEYCODE_ENTER ||
                        native.keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER
                    if (isSelectKey && native.action == KeyEvent.ACTION_DOWN && native.isLongPress) {
                        onLongClick()
                        true
                    } else {
                        false
                    }
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
                .shadow(elevation = elevation, shape = shape, clip = false)
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xD9162033),
                            Color(0xE60B1220)
                        )
                    )
                )
                .border(
                    border = BorderStroke(
                        width = when {
                            isMoving -> 3.dp
                            isFocused -> 2.5.dp
                            else -> 1.dp
                        },
                        color = borderColor
                    ),
                    shape = shape
                )
                .focusable(interactionSource = interactionSource)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                    onLongClick = onLongClick
                ),
            contentAlignment = Alignment.Center
        ) {
            if (tileStyle == TileStyle.BANNER && bannerBitmap != null) {
                Image(
                    bitmap = bannerBitmap,
                    contentDescription = app.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = app.label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size((62.dp * buttonScale).coerceIn(40.dp, 112.dp))
                        .clip(RoundedCornerShape(14.dp))
                )
            } else {
                Text(
                    text = app.label.take(2).uppercase(),
                    color = Color.White,
                    fontSize = (24f * buttonScale).coerceIn(16f, 38f).sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (isMoving) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xE60EA5E9))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "◀ ▲ ▼ ▶",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else if (isFocused) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.14f),
                                    Color.Transparent,
                                    Color.Transparent
                                )
                            )
                        )
                )
            }
        }

        if (showLabel) {
            Text(
                text = app.label,
                color = if (isFocused || isMoving) Color.White else Color.White.copy(alpha = 0.80f),
                fontSize = (13f * buttonScale).coerceIn(11f, 18f).sp,
                fontWeight = if (isFocused || isMoving) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 7.dp, start = 4.dp, end = 4.dp)
            )
        }
    }
}

private fun Drawable.toSafeImageBitmap(width: Int, height: Int): ImageBitmap? {
    return runCatching {
        if (this is BitmapDrawable && bitmap != null && !bitmap.isRecycled) {
            return bitmap.asImageBitmap()
        }
        val targetW = intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(width) ?: width
        val targetH = intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(height) ?: height
        val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        setBounds(0, 0, canvas.width, canvas.height)
        draw(canvas)
        bmp.asImageBitmap()
    }.getOrNull()
}
