package com.gtvhome.launcher.service

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.provider.Settings
import android.text.TextUtils
import android.view.accessibility.AccessibilityEvent
import com.gtvhome.launcher.MainActivity

/**
 * Lightweight AccessibilityService (similar to Projectivy's "Override current launcher")
 * that intercepts navigation back to the stock Google TV / Android TV launcher and
 * brings GTV Home to the front instead.
 *
 * Strictly matches only known stock launcher packages so system settings, dialogs,
 * and Google TV's standard Ambient Mode / Google Photos screensaver are never interrupted.
 */
class LauncherOverrideService : AccessibilityService() {

    private var lastRedirectElapsedMs: Long = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        if (!isOverrideEnabled(this)) return

        val pkg = event.packageName?.toString() ?: return
        if (!STOCK_LAUNCHER_PACKAGES.contains(pkg)) return

        val now = SystemClock.elapsedRealtime()
        if (now - lastRedirectElapsedMs < REDIRECT_DEBOUNCE_MS) return
        lastRedirectElapsedMs = now

        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            )
        }
        runCatching { startActivity(intent) }
    }

    override fun onInterrupt() {
        // No-op
    }

    companion object {
        private const val PREFS_NAME = "gtv_home_override"
        private const val KEY_OVERRIDE_ENABLED = "override_stock_launcher"
        private const val REDIRECT_DEBOUNCE_MS = 350L

        private val STOCK_LAUNCHER_PACKAGES = setOf(
            "com.google.android.apps.tv.launcherx",
            "com.google.android.tvlauncher",
            "com.google.android.leanbacklauncher"
        )

        fun isOverrideEnabled(context: Context): Boolean {
            return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_OVERRIDE_ENABLED, false)
        }

        fun setOverrideEnabled(context: Context, enabled: Boolean) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_OVERRIDE_ENABLED, enabled)
                .apply()
        }

        fun isAccessibilityServiceEnabled(context: Context): Boolean {
            val expectedComponent = ComponentName(context, LauncherOverrideService::class.java)
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false

            val splitter = TextUtils.SimpleStringSplitter(':')
            splitter.setString(enabledServices)
            while (splitter.hasNext()) {
                val componentName = ComponentName.unflattenFromString(splitter.next())
                if (componentName == expectedComponent) {
                    return true
                }
            }
            return false
        }
    }
}
