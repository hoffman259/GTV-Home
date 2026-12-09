package com.gtvhome.launcher.data

import android.content.Intent
import android.graphics.drawable.Drawable

data class AppInfo(
    val packageName: String,
    val label: String,
    val banner: Drawable?,
    val icon: Drawable?,
    val isStreamingService: Boolean,
    val launchIntent: Intent
)
