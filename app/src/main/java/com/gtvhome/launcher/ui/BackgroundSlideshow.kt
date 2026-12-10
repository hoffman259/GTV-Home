package com.gtvhome.launcher.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.gtvhome.launcher.R
import com.gtvhome.launcher.data.NationalParkPhoto

@Composable
fun BackgroundSlideshow(
    currentPhoto: NationalParkPhoto,
    nextPhoto: NationalParkPhoto,
    intervalSeconds: Int,
    dimPercent: Int,
    isViewingPhoto: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Preload the upcoming National Park photo into memory & disk cache for seamless crossfades
    LaunchedEffect(nextPhoto.imageUrl) {
        val preloadRequest = ImageRequest.Builder(context)
            .data(nextPhoto.imageUrl)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .build()
        context.imageLoader.enqueue(preloadRequest)
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Offline / initial fallback scenic vector layer
        Image(
            painter = painterResource(id = R.drawable.fallback_scenery),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Smooth 2.5s crossfade between National Park photos with subtle Ken Burns slow zoom
        Crossfade(
            targetState = currentPhoto,
            animationSpec = tween(durationMillis = 2500),
            label = "national_park_crossfade"
        ) { photo ->
            val scale = remember(photo.imageUrl) { Animatable(1.0f) }

            LaunchedEffect(photo.imageUrl, intervalSeconds) {
                scale.snapTo(1.0f)
                scale.animateTo(
                    targetValue = 1.07f,
                    animationSpec = tween(
                        durationMillis = (intervalSeconds.coerceAtLeast(10) * 1000) + 2500,
                        easing = LinearEasing
                    )
                )
            }

            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(photo.imageUrl)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .build(),
                contentDescription = photo.caption,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    }
            )
        }

        // Smoothly lift the dark scrim to 0% when viewing the National Park photo by itself
        val scrimMultiplier by animateFloatAsState(
            targetValue = if (isViewingPhoto) 0f else 1f,
            animationSpec = tween(durationMillis = 380),
            label = "scrim_photo_view"
        )
        val baseDim = (dimPercent / 100f).coerceIn(0f, 0.75f) * scrimMultiplier
        if (scrimMultiplier > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = (baseDim * 0.85f + 0.12f * scrimMultiplier).coerceAtMost(0.85f)),
                            0.28f to Color.Black.copy(alpha = baseDim * 0.55f),
                            0.65f to Color.Black.copy(alpha = (baseDim * 0.90f).coerceAtMost(0.80f)),
                            1.0f to Color.Black.copy(alpha = (baseDim + 0.18f * scrimMultiplier).coerceAtMost(0.90f))
                        )
                    )
            )
        }
    }
}
