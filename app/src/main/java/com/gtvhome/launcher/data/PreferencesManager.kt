package com.gtvhome.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "gtv_home_prefs")

enum class TileStyle(val label: String) {
    BANNER("Wide Banner (16:9)"),
    SQUARE("Square Card (1:1)")
}

data class LauncherSettings(
    val buttonScale: Float = 1.0f,
    val tileStyle: TileStyle = TileStyle.BANNER,
    val slideshowIntervalSeconds: Int = 60,
    val backgroundDimPercent: Int = 35,
    val shufflePhotos: Boolean = true,
    val showParkCaption: Boolean = true,
    val showAppLabels: Boolean = true,
    val streamingOnly: Boolean = false,
    val overrideStockLauncher: Boolean = false,
    val hiddenPackages: Set<String> = emptySet(),
    val customOrder: List<String> = emptyList()
)

class PreferencesManager(private val context: Context) {

    private object Keys {
        val BUTTON_SCALE = floatPreferencesKey("button_scale")
        val TILE_STYLE = stringPreferencesKey("tile_style")
        val SLIDESHOW_INTERVAL = intPreferencesKey("slideshow_interval_seconds")
        val BACKGROUND_DIM = intPreferencesKey("background_dim_percent")
        val SHUFFLE_PHOTOS = booleanPreferencesKey("shuffle_photos")
        val SHOW_PARK_CAPTION = booleanPreferencesKey("show_park_caption")
        val SHOW_APP_LABELS = booleanPreferencesKey("show_app_labels")
        val STREAMING_ONLY = booleanPreferencesKey("streaming_only")
        val OVERRIDE_STOCK_LAUNCHER = booleanPreferencesKey("override_stock_launcher")
        val HIDDEN_PACKAGES = stringSetPreferencesKey("hidden_packages")
        val CUSTOM_ORDER = stringPreferencesKey("custom_order")
    }

    val settingsFlow: Flow<LauncherSettings> = context.dataStore.data.map { prefs ->
        val tileStyleName = prefs[Keys.TILE_STYLE] ?: TileStyle.BANNER.name
        val tileStyle = runCatching { TileStyle.valueOf(tileStyleName) }.getOrDefault(TileStyle.BANNER)
        val orderRaw = prefs[Keys.CUSTOM_ORDER].orEmpty()
        val customOrder = if (orderRaw.isBlank()) emptyList() else orderRaw.split(",").filter { it.isNotBlank() }

        LauncherSettings(
            buttonScale = (prefs[Keys.BUTTON_SCALE] ?: 1.0f).coerceIn(MIN_SCALE, MAX_SCALE),
            tileStyle = tileStyle,
            slideshowIntervalSeconds = prefs[Keys.SLIDESHOW_INTERVAL] ?: DEFAULT_INTERVAL_SECONDS,
            backgroundDimPercent = (prefs[Keys.BACKGROUND_DIM] ?: 35).coerceIn(0, 75),
            shufflePhotos = prefs[Keys.SHUFFLE_PHOTOS] ?: true,
            showParkCaption = prefs[Keys.SHOW_PARK_CAPTION] ?: true,
            showAppLabels = prefs[Keys.SHOW_APP_LABELS] ?: true,
            streamingOnly = prefs[Keys.STREAMING_ONLY] ?: false,
            overrideStockLauncher = prefs[Keys.OVERRIDE_STOCK_LAUNCHER] ?: false,
            hiddenPackages = prefs[Keys.HIDDEN_PACKAGES] ?: emptySet(),
            customOrder = customOrder
        )
    }

    suspend fun setButtonScale(scale: Float) {
        val clamped = ((scale * 10f).toInt() / 10f).coerceIn(MIN_SCALE, MAX_SCALE)
        context.dataStore.edit { it[Keys.BUTTON_SCALE] = clamped }
    }

    suspend fun setTileStyle(style: TileStyle) {
        context.dataStore.edit { it[Keys.TILE_STYLE] = style.name }
    }

    suspend fun setSlideshowIntervalSeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.SLIDESHOW_INTERVAL] = seconds.coerceAtLeast(10) }
    }

    suspend fun setBackgroundDimPercent(percent: Int) {
        context.dataStore.edit { it[Keys.BACKGROUND_DIM] = percent.coerceIn(0, 75) }
    }

    suspend fun setShufflePhotos(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHUFFLE_PHOTOS] = enabled }
    }

    suspend fun setShowParkCaption(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_PARK_CAPTION] = enabled }
    }

    suspend fun setShowAppLabels(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_APP_LABELS] = enabled }
    }

    suspend fun setStreamingOnly(enabled: Boolean) {
        context.dataStore.edit { it[Keys.STREAMING_ONLY] = enabled }
    }

    suspend fun setOverrideStockLauncher(enabled: Boolean) {
        context.dataStore.edit { it[Keys.OVERRIDE_STOCK_LAUNCHER] = enabled }
    }

    suspend fun setAppHidden(packageName: String, hidden: Boolean) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.HIDDEN_PACKAGES]?.toMutableSet() ?: mutableSetOf()
            if (hidden) current.add(packageName) else current.remove(packageName)
            prefs[Keys.HIDDEN_PACKAGES] = current
        }
    }

    suspend fun setCustomOrder(order: List<String>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CUSTOM_ORDER] = order.joinToString(",")
        }
    }

    companion object {
        const val MIN_SCALE = 0.6f
        const val MAX_SCALE = 1.6f
        const val SCALE_STEP = 0.1f
        const val DEFAULT_INTERVAL_SECONDS = 60

        val INTERVAL_PRESETS = listOf(15, 30, 45, 60, 90, 120, 300, 600)

        fun formatInterval(seconds: Int): String = when {
            seconds < 60 -> "${seconds}s"
            seconds % 60 == 0 -> "${seconds / 60} min"
            else -> "${seconds / 60}m ${seconds % 60}s"
        }
    }
}
