package com.gtvhome.launcher.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.gtvhome.launcher.data.SeasonSyncItem
import com.gtvhome.launcher.data.ServiceHubData
import kotlinx.coroutines.delay

@Composable
fun ServiceHubScreen(
    hubData: ServiceHubData,
    onOpenServiceApp: () -> Unit,
    onSelectItem: (SeasonSyncItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val firstCardFocus = remember { FocusRequester() }
    val openAppFocus = remember { FocusRequester() }

    LaunchedEffect(hubData.app.packageName) {
        delay(60)
        if (hubData.continueWatching.isNotEmpty() || hubData.finishedWatching.isNotEmpty()) {
            runCatching { firstCardFocus.requestFocus() }
        } else {
            runCatching { openAppFocus.requestFocus() }
        }
    }

    val bannerBitmap = remember(hubData.app.packageName, hubData.app.banner) {
        hubData.app.banner?.toHubBitmap(320, 180)
    }
    val iconBitmap = remember(hubData.app.packageName, hubData.app.icon) {
        hubData.app.icon?.toHubBitmap(160, 160)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 24.dp, bottom = 44.dp)
    ) {
        // Shrunk streaming service header + "Open [App]" button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 44.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Shrunk service icon / banner tile at the top
                Box(
                    modifier = Modifier
                        .width(108.dp)
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xE60F172A))
                        .border(1.5.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (bannerBitmap != null) {
                        Image(
                            bitmap = bannerBitmap,
                            contentDescription = hubData.app.label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (iconBitmap != null) {
                        Image(
                            bitmap = iconBitmap,
                            contentDescription = hubData.app.label,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(40.dp)
                        )
                    } else {
                        Text(
                            text = hubData.app.label.take(2).uppercase(),
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = hubData.app.label,
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Synced via SeasonSync • Press Back for all apps",
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 12.sp
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                OpenServiceButton(
                    label = "Open ${hubData.app.label}",
                    onClick = onOpenServiceApp,
                    modifier = Modifier.focusRequester(openAppFocus)
                )
            }
        }

        Spacer(modifier = Modifier.height(26.dp))

        // Row 1: Continue Watching flip cards
        if (hubData.continueWatching.isNotEmpty()) {
            SectionRowHeader(
                title = "Continue Watching",
                count = hubData.continueWatching.size
            )
            Spacer(modifier = Modifier.height(12.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 44.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                itemsIndexed(
                    items = hubData.continueWatching,
                    key = { _, item -> "cw_${item.externalId}" }
                ) { index, item ->
                    ShowFlipCard(
                        item = item,
                        onClick = { onSelectItem(item) },
                        modifier = if (index == 0) Modifier.focusRequester(firstCardFocus) else Modifier
                    )
                }
            }
            Spacer(modifier = Modifier.height(28.dp))
        }

        // Row 2: Finished Watching flip cards
        if (hubData.finishedWatching.isNotEmpty()) {
            SectionRowHeader(
                title = "Finished Watching",
                count = hubData.finishedWatching.size
            )
            Spacer(modifier = Modifier.height(12.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 44.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                itemsIndexed(
                    items = hubData.finishedWatching,
                    key = { _, item -> "fin_${item.externalId}" }
                ) { index, item ->
                    ShowFlipCard(
                        item = item,
                        onClick = { onSelectItem(item) },
                        modifier = if (index == 0 && hubData.continueWatching.isEmpty()) {
                            Modifier.focusRequester(firstCardFocus)
                        } else {
                            Modifier
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionRowHeader(title: String, count: Int) {
    Row(
        modifier = Modifier.padding(horizontal = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.3.sp
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.14f))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(
                text = count.toString(),
                color = Color(0xFF7DD3FC),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun OpenServiceButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(if (isFocused) 1.07f else 1f, label = "open_svc_scale")
    val bgColor by animateColorAsState(
        if (isFocused) Color(0xFF38BDF8) else Color.Black.copy(alpha = 0.48f),
        label = "open_svc_bg"
    )
    val contentColor by animateColorAsState(
        if (isFocused) Color(0xFF082F49) else Color.White,
        label = "open_svc_fg"
    )

    Row(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(22.dp))
            .background(bgColor)
            .border(
                BorderStroke(
                    width = if (isFocused) 2.dp else 1.dp,
                    color = if (isFocused) Color.White else Color.White.copy(alpha = 0.24f)
                ),
                shape = RoundedCornerShape(22.dp)
            )
            .focusable(interactionSource = interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            color = contentColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun ShowFlipCard(
    item: SeasonSyncItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    // Pause briefly on focus before 3D-flipping so rapid Left/Right browsing stays crisp
    var flipped by remember { mutableStateOf(false) }
    LaunchedEffect(isFocused) {
        if (isFocused) {
            delay(450)
            flipped = true
        } else {
            flipped = false
        }
    }

    val rotationY by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 210f),
        label = "flip_card_rotation"
    )
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.08f else 1.0f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 400f),
        label = "flip_card_scale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.18f),
        label = "flip_card_border"
    )

    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .zIndex(if (isFocused) 10f else 0f)
            .scale(scale)
            .width(154.dp)
            .height(230.dp)
            .graphicsLayer {
                this.rotationY = rotationY
                cameraDistance = 14f * density
            }
            .shadow(elevation = if (isFocused) 20.dp else 6.dp, shape = shape, clip = false)
            .clip(shape)
            .border(
                BorderStroke(if (isFocused) 2.5.dp else 1.dp, borderColor),
                shape = shape
            )
            .focusable(interactionSource = interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        if (rotationY <= 90f) {
            // FRONT FACE: Poster Art + Title & Episode Badge
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0F172A))
            ) {
                if (item.posterUrl.isNotBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(item.posterUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Bottom gradient + title & badge
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.78f),
                                    Color.Black.copy(alpha = 0.94f)
                                )
                            )
                        )
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        if (item.badge.isNotBlank()) {
                            Text(
                                text = item.badge,
                                color = Color(0xFF7DD3FC),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = item.title,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } else {
            // BACK FACE: Counter-rotated 180° so text reads normally, showing details + Play CTA
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { this.rotationY = 180f }
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xF50F172A), Color(0xFA08101E))
                        )
                    )
                    .padding(12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = item.title,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val metaBadge = item.badge.ifBlank {
                            if (item.mediaType.equals("movie", ignoreCase = true)) "Movie" else "Series"
                        }
                        Text(
                            text = metaBadge,
                            color = Color(0xFF38BDF8),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (item.overview.isNotBlank()) {
                            Text(
                                text = item.overview,
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                maxLines = 5,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF38BDF8))
                            .padding(vertical = 7.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color(0xFF082F49),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (item.isFinished) "Watch Again" else "Play",
                            color = Color(0xFF082F49),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

private fun Drawable.toHubBitmap(width: Int, height: Int): ImageBitmap? {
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
