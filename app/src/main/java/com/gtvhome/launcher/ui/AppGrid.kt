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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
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

@Composable
fun AppGrid(
    apps: List<AppInfo>,
    buttonScale: Float,
    tileStyle: TileStyle,
    showAppLabels: Boolean,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    val firstItemFocusRequester = remember { FocusRequester() }

    LaunchedEffect(apps.isNotEmpty()) {
        if (apps.isNotEmpty()) {
            runCatching { firstItemFocusRequester.requestFocus() }
        }
    }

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

    val baseMinWidth = when (tileStyle) {
        TileStyle.BANNER -> 178.dp
        TileStyle.SQUARE -> 132.dp
    }
    val targetMinWidth = (baseMinWidth * buttonScale).coerceIn(82.dp, 320.dp)
    val spacing = (18.dp * buttonScale).coerceIn(12.dp, 26.dp)

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = targetMinWidth),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 44.dp,
            end = 44.dp,
            top = 18.dp,
            bottom = 48.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalArrangement = Arrangement.spacedBy(spacing + 4.dp)
    ) {
        itemsIndexed(
            items = apps,
            key = { _, app -> app.packageName }
        ) { index, app ->
            AppTile(
                app = app,
                tileStyle = tileStyle,
                buttonScale = buttonScale,
                showLabel = showAppLabels,
                onClick = { onAppClick(app) },
                onLongClick = { onAppLongClick(app) },
                modifier = if (index == 0) {
                    Modifier.focusRequester(firstItemFocusRequester)
                } else {
                    Modifier
                }
            )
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
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val focusScale by animateFloatAsState(
        targetValue = if (isFocused) 1.08f else 1.0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "tile_focus_scale"
    )
    val elevation by animateDpAsState(
        targetValue = if (isFocused) 18.dp else 4.dp,
        label = "tile_elevation"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) Color.White else Color.White.copy(alpha = 0.16f),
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
            .zIndex(if (isFocused) 10f else 0f)
            .scale(focusScale)
            .onPreviewKeyEvent { keyEvent ->
                val native = keyEvent.nativeKeyEvent
                val isSelectKey = native.keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                    native.keyCode == KeyEvent.KEYCODE_ENTER ||
                    native.keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER
                if (isSelectKey && native.action == KeyEvent.ACTION_DOWN && native.isLongPress) {
                    onLongClick()
                    true
                } else {
                    false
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
                        width = if (isFocused) 2.5.dp else 1.dp,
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

            // Subtle glossy highlight border when focused
            if (isFocused) {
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
                color = if (isFocused) Color.White else Color.White.copy(alpha = 0.80f),
                fontSize = (13f * buttonScale).coerceIn(11f, 18f).sp,
                fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Normal,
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
