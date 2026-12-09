package com.gtvhome.launcher.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppRepository(private val context: Context) {

    suspend fun loadInstalledApps(): List<AppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val selfPackage = context.packageName

        val leanbackIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        val standardIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

        val leanbackResolved = pm.queryIntentActivities(leanbackIntent, PackageManager.MATCH_ALL)
        val standardResolved = pm.queryIntentActivities(standardIntent, PackageManager.MATCH_ALL)

        val byPackage = LinkedHashMap<String, ResolveInfo>()
        for (ri in leanbackResolved) {
            val pkg = ri.activityInfo?.packageName ?: continue
            if (pkg == selfPackage) continue
            byPackage.putIfAbsent(pkg, ri)
        }
        for (ri in standardResolved) {
            val pkg = ri.activityInfo?.packageName ?: continue
            if (pkg == selfPackage) continue
            // Include standard launcher apps too if they are streaming services or have a banner
            if (!byPackage.containsKey(pkg)) {
                val isKnownStreaming = isKnownStreamingPackage(pkg)
                val hasBanner = (ri.activityInfo?.banner ?: 0) != 0 ||
                    (ri.activityInfo?.applicationInfo?.banner ?: 0) != 0
                if (isKnownStreaming || hasBanner) {
                    byPackage[pkg] = ri
                }
            }
        }

        byPackage.values.mapNotNull { ri ->
            val activityInfo = ri.activityInfo ?: return@mapNotNull null
            val pkg = activityInfo.packageName
            val launchIntent = pm.getLeanbackLaunchIntentForPackage(pkg)
                ?: pm.getLaunchIntentForPackage(pkg)
                ?: return@mapNotNull null

            val label = ri.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
            val banner: Drawable? = runCatching {
                activityInfo.loadBanner(pm) ?: activityInfo.applicationInfo.loadBanner(pm)
            }.getOrNull()
            val icon: Drawable? = runCatching {
                ri.loadIcon(pm)
            }.getOrNull()

            AppInfo(
                packageName = pkg,
                label = label,
                banner = banner,
                icon = icon,
                isStreamingService = isKnownStreamingPackage(pkg),
                launchIntent = launchIntent
            )
        }.sortedWith(
            compareByDescending<AppInfo> { it.isStreamingService }
                .thenBy { streamingPriority(it.packageName) }
                .thenBy { it.label.lowercase() }
        )
    }

    companion object {
        private val STREAMING_PRIORITY = listOf(
            "com.netflix.ninja",
            "com.netflix.mediaclient",
            "com.google.android.youtube.tv",
            "com.teamsmart.videomanager.tv",
            "com.liskovsoft.smarttubetv.beta",
            "com.liskovsoft.smarttubetv",
            "com.google.android.youtube.tvunplugged",
            "com.disney.disneyplus",
            "com.amazon.amazonvideo.livingroom",
            "com.hulu.livingroomplus",
            "com.hulu.plus",
            "com.wbd.stream",
            "com.hbo.hbonow",
            "com.apple.atve.androidtv.appletv",
            "com.peacocktv.peacockandroid",
            "com.cbs.ott",
            "com.plexapp.android",
            "org.jellyfin.androidtv",
            "tv.emby.embyatv",
            "com.stremio.one",
            "org.xbmc.kodi",
            "com.espn.score_center",
            "com.espn.gtv",
            "tv.twitch.android.app",
            "com.spotify.tv.android",
            "com.tubitv",
            "tv.pluto.android",
            "com.crunchyroll.crunchyroid",
            "com.sling",
            "tv.fubo.mobile",
            "com.philo.philo.google",
            "com.discovery.discoveryplus.androidtv",
            "com.starz.starzplay.android",
            "com.showtime.standalone",
            "air.com.vudu.air.DownloaderTablet",
            "com.google.android.videos",
            "com.google.android.apps.youtube.music",
            "com.pandora.android.atv",
            "com.amazon.music.tv",
            "ar.tvplayer.tv",
            "com.haystack.android",
            "com.nebula.tv",
            "tv.dropout.androidtv",
            "com.kanopy.tv",
            "com.criterionchannel.androidtv",
            "com.curiosity.curiositystream.androidtv",
            "com.pbs.video",
            "com.foxnews.android",
            "com.nbcuni.nbc.androidtv",
            "com.abc.abcnews",
            "com.nfl.nflplus",
            "com.mlb.android",
            "com.nba.leaguepass",
            "com.dazn",
            "com.bbc.iplayer.androidtv",
            "com.britbox.us",
            "com.amcplus.androidtv",
            "com.mgmplus.androidtv",
            "com.roku.therokuchannel"
        )

        private val STREAMING_KEYWORDS = listOf(
            "netflix", "youtube", "disney", "hulu", "amazonvideo", "primevideo",
            "peacock", "paramount", "plex", "jellyfin", "emby", "kodi", "stremio",
            "twitch", "spotify", "tubi", "pluto", "crunchyroll", "espn", "sling",
            "fubo", "philo", "discovery", "starz", "showtime", "vudu", "fandango",
            "appletv", "hbo", "wbd.stream", "smarttube", "tivimate", "kanopy",
            "nebula", "dropout", "britbox", "dazn", "roku", "pandora", "pbs",
            "amcplus", "mgmplus", "curiositystream", "criterion", "mubi", "shudder"
        )

        fun isKnownStreamingPackage(packageName: String): Boolean {
            val lower = packageName.lowercase()
            if (STREAMING_PRIORITY.contains(lower)) return true
            return STREAMING_KEYWORDS.any { lower.contains(it) }
        }

        private fun streamingPriority(packageName: String): Int {
            val idx = STREAMING_PRIORITY.indexOf(packageName.lowercase())
            return if (idx >= 0) idx else Int.MAX_VALUE
        }
    }
}
