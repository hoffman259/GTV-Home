package com.gtvhome.launcher.ui

import android.view.KeyEvent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gtvhome.launcher.data.NationalParkPhoto
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TopBar(
    currentPhoto: NationalParkPhoto,
    showParkCaption: Boolean,
    isViewingPhoto: Boolean,
    onPhotoFocusChanged: (Boolean) -> Unit,
    onExitPhotoView: () -> Unit,
    onNextPhoto: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var clockText by remember { mutableStateOf(formatCurrentTime()) }

    LaunchedEffect(Unit) {
        while (true) {
            clockText = formatCurrentTime()
            delay(5_000L)
        }
    }

    val rightSideAlpha by animateFloatAsState(
        targetValue = if (isViewingPhoto) 0f else 1f,
        animationSpec = tween(durationMillis = 320),
        label = "topbar_right_alpha"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 44.dp, vertical = 22.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Focusable National Park caption pill — focusing hides all icons to view photo unobstructed
        Box(modifier = Modifier.weight(1f)) {
            if (showParkCaption) {
                ParkCaptionPill(
                    caption = currentPhoto.caption,
                    onFocusChanged = onPhotoFocusChanged,
                    onDownPressed = onExitPhotoView,
                    onClick = onNextPhoto
                )
            }
        }

        // Right: Minimal Clock + subtle Settings gear (fades away during pure photo view)
        Row(
            modifier = Modifier.alpha(rightSideAlpha),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = clockText,
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 24.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = 0.5.sp
            )

            SettingsGearButton(onClick = onOpenSettings)
        }
    }
}

@Composable
private fun ParkCaptionPill(
    caption: String,
    onFocusChanged: (Boolean) -> Unit,
    onDownPressed: () -> Unit,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val bgColor by animateColorAsState(
        if (isFocused) Color.Black.copy(alpha = 0.58f) else Color.Transparent,
        label = "caption_bg"
    )
    val borderColor by animateColorAsState(
        if (isFocused) Color.White.copy(alpha = 0.85f) else Color.Transparent,
        label = "caption_border"
    )

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bgColor)
            .border(BorderStroke(1.5.dp, borderColor), RoundedCornerShape(20.dp))
            .onFocusChanged { state -> onFocusChanged(state.isFocused) }
            .onPreviewKeyEvent { keyEvent ->
                val native = keyEvent.nativeKeyEvent
                if (isFocused && native.action == KeyEvent.ACTION_DOWN) {
                    when (native.keyCode) {
                        KeyEvent.KEYCODE_DPAD_DOWN -> {
                            onDownPressed()
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
            .focusable(interactionSource = interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Place,
            contentDescription = null,
            tint = Color(0xFF7DD3FC).copy(alpha = if (isFocused) 1f else 0.85f),
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = caption,
            color = if (isFocused) Color.White else Color.White.copy(alpha = 0.72f),
            fontSize = 13.sp,
            fontWeight = if (isFocused) FontWeight.Medium else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SettingsGearButton(
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(if (isFocused) 1.15f else 1f, label = "settings_gear_scale")
    val bgColor by animateColorAsState(
        if (isFocused) Color.White else Color.Black.copy(alpha = 0.28f),
        label = "settings_gear_bg"
    )
    val iconColor by animateColorAsState(
        if (isFocused) Color(0xFF0F172A) else Color.White.copy(alpha = 0.72f),
        label = "settings_gear_icon"
    )

    Box(
        modifier = Modifier
            .scale(scale)
            .size(38.dp)
            .clip(CircleShape)
            .background(bgColor)
            .border(
                border = BorderStroke(
                    width = if (isFocused) 2.dp else 1.dp,
                    color = if (isFocused) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.14f)
                ),
                shape = CircleShape
            )
            .focusable(interactionSource = interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Settings,
            contentDescription = "Settings",
            tint = iconColor,
            modifier = Modifier.size(20.dp)
        )
    }
}

private fun formatCurrentTime(): String {
    val sdf = SimpleDateFormat("h:mm a", Locale.getDefault())
    return sdf.format(Date())
}
