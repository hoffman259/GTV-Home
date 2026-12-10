package com.gtvhome.launcher.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class SeasonSyncItem(
    val externalId: String,
    val title: String,
    val mediaType: String,
    val services: List<String>,
    val status: String, // "watching" or "finished"
    val posterUrl: String,
    val overview: String,
    val badge: String,
    val watchUrls: Map<String, String>,
    val updatedAtMs: Long
) {
    val isContinueWatching: Boolean
        get() = status.equals("watching", ignoreCase = true)

    val isFinished: Boolean
        get() = status.equals("finished", ignoreCase = true) ||
            status.equals("completed", ignoreCase = true) ||
            status.equals("watched", ignoreCase = true)
}

data class ServiceHubData(
    val app: AppInfo,
    val serviceId: String,
    val continueWatching: List<SeasonSyncItem>,
    val finishedWatching: List<SeasonSyncItem>
) {
    val hasAnyItems: Boolean
        get() = continueWatching.isNotEmpty() || finishedWatching.isNotEmpty()
}

class SeasonSyncRepository(private val context: Context) {

    @Volatile
    private var cachedItems: List<SeasonSyncItem> = emptyList()

    @Volatile
    private var bridgeAvailable: Boolean = false

    suspend fun refreshLibrary(): Boolean = withContext(Dispatchers.IO) {
        try {
            val uri = Uri.parse(BRIDGE_CONTENT_URI)
            val cursor = context.contentResolver.query(uri, null, null, null, null)
            if (cursor == null) {
                bridgeAvailable = false
                cachedItems = emptyList()
                return@withContext false
            }

            cursor.use { c ->
                val items = mutableListOf<SeasonSyncItem>()
                val jsonIdx = c.getColumnIndex(COL_LIBRARY_JSON)
                if (jsonIdx >= 0 && c.moveToFirst()) {
                    val rawJson = c.getString(jsonIdx).orEmpty()
                    if (rawJson.isNotBlank()) {
                        items.addAll(parseLibraryJson(rawJson))
                    }
                }
                cachedItems = items
                bridgeAvailable = true
                return@withContext true
            }
        } catch (_: Exception) {
            bridgeAvailable = false
            return@withContext false
        }
    }

    fun getServiceHubForApp(app: AppInfo): ServiceHubData? {
        if (!bridgeAvailable) return null
        val serviceId = packageToServiceId(app.packageName) ?: return null

        val matching = cachedItems.filter { item ->
            item.services.any { it.equals(serviceId, ignoreCase = true) }
        }
        if (matching.isEmpty()) return null

        val continueWatching = matching
            .filter { it.isContinueWatching }
            .sortedByDescending { it.updatedAtMs }

        val finishedWatching = matching
            .filter { it.isFinished }
            .sortedByDescending { it.updatedAtMs }

        if (continueWatching.isEmpty() && finishedWatching.isEmpty()) return null

        return ServiceHubData(
            app = app,
            serviceId = serviceId,
            continueWatching = continueWatching,
            finishedWatching = finishedWatching
        )
    }

    fun launchShowOrApp(app: AppInfo, serviceId: String, item: SeasonSyncItem) {
        val deepLink = item.watchUrls[serviceId]?.takeIf { it.startsWith("http") || it.contains("://") }
        if (deepLink != null) {
            val deepIntent = Intent(Intent.ACTION_VIEW, Uri.parse(deepLink)).apply {
                setPackage(app.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val launchedScoped = runCatching {
                context.startActivity(deepIntent)
                true
            }.getOrDefault(false)
            if (launchedScoped) return

            val genericDeepIntent = Intent(Intent.ACTION_VIEW, Uri.parse(deepLink)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val launchedGeneric = runCatching {
                context.startActivity(genericDeepIntent)
                true
            }.getOrDefault(false)
            if (launchedGeneric) return
        }

        // Fallback: open the streaming service app directly
        runCatching {
            val fallback = Intent(app.launchIntent).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
        }
    }

    private fun parseLibraryJson(rawJson: String): List<SeasonSyncItem> {
        val arr = runCatching { JSONArray(rawJson) }.getOrNull() ?: return emptyList()
        val result = ArrayList<SeasonSyncItem>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val externalId = obj.optString("externalId", "").trim()
            val title = obj.optString("title", "").trim()
            if (externalId.isEmpty() || title.isEmpty()) continue

            val servicesArr = obj.optJSONArray("services")
            val services = mutableListOf<String>()
            if (servicesArr != null) {
                for (j in 0 until servicesArr.length()) {
                    val s = servicesArr.optString(j, "").trim()
                    if (s.isNotEmpty()) services.add(s)
                }
            }
            val sourceService = obj.optString("sourceService", "").trim()
            if (sourceService.isNotEmpty() && services.none { it.equals(sourceService, ignoreCase = true) }) {
                services.add(sourceService)
            }

            val watchUrlsObj: JSONObject? = obj.optJSONObject("watchUrls")
            val watchUrls = mutableMapOf<String, String>()
            if (watchUrlsObj != null) {
                val keys = watchUrlsObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = watchUrlsObj.optString(k, "").trim()
                    if (v.isNotEmpty()) watchUrls[k] = v
                }
            }

            result.add(
                SeasonSyncItem(
                    externalId = externalId,
                    title = title,
                    mediaType = obj.optString("mediaType", "tv"),
                    services = services,
                    status = obj.optString("status", "watching"),
                    posterUrl = obj.optString("posterUrl", "").trim(),
                    overview = obj.optString("overview", "").trim(),
                    badge = obj.optString("badge", "").trim(),
                    watchUrls = watchUrls,
                    updatedAtMs = obj.optLong("updatedAtMs", 0L)
                )
            )
        }
        return result
    }

    companion object {
        const val BRIDGE_CONTENT_URI = "content://com.seasonsync.app.gtvbridge/library"
        const val COL_LIBRARY_JSON = "library_json"

        private val PACKAGE_TO_SERVICE = mapOf(
            "com.netflix.ninja" to "netflix",
            "com.netflix.mediaclient" to "netflix",
            "com.disney.disneyplus" to "disney_plus",
            "com.amazon.amazonvideo.livingroom" to "prime_video",
            "com.amazon.avod.thirdpartyclient" to "prime_video",
            "com.wbd.stream" to "max",
            "com.hbo.hbonow" to "max",
            "com.hbo.hbomax" to "max",
            "com.apple.atve.androidtv.appletv" to "apple_tv",
            "com.apple.atve.sony.appletv" to "apple_tv",
            "com.apple.atve.amazon.appletv" to "apple_tv",
            "com.hulu.livingroomplus" to "hulu",
            "com.hulu.plus" to "hulu",
            "com.peacocktv.peacockandroid" to "peacock",
            "com.cbs.ott" to "paramount_plus",
            "com.cbs.app" to "paramount_plus",
            "com.crunchyroll.crunchyroid" to "crunchyroll"
        )

        fun packageToServiceId(packageName: String): String? {
            return PACKAGE_TO_SERVICE[packageName.lowercase()]
        }
    }
}
