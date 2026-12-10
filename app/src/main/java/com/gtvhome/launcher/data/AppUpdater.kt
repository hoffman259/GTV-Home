package com.gtvhome.launcher.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.gtvhome.launcher.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

sealed class UpdateState {
    data object Idle : UpdateState()
    data object Checking : UpdateState()
    data class UpToDate(val currentVersion: String) : UpdateState()
    data class Available(val latestVersion: String, val downloadUrl: String) : UpdateState()
    data class Downloading(val latestVersion: String, val progressPercent: Int) : UpdateState()
    data class ReadyToInstall(val latestVersion: String, val apkFile: File) : UpdateState()
    data class Error(val message: String) : UpdateState()
}

class AppUpdater(private val context: Context) {

    private val client = OkHttpClient.Builder().build()

    suspend fun checkForUpdate(): UpdateState = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(LATEST_RELEASE_API)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "GTVHome/${BuildConfig.VERSION_NAME}")
                .build()

            client.newCall(request).execute().use { response ->
                if (response.code == 404) {
                    return@withContext UpdateState.Error(
                        "No public release found (make repo public on GitHub for OTA updates)"
                    )
                }
                if (!response.isSuccessful) {
                    return@withContext UpdateState.Error("Update check failed (HTTP ${response.code})")
                }

                val body = response.body?.string().orEmpty()
                val json = JSONObject(body)
                val tagName = json.optString("tag_name", "").trim()
                val latestVersion = tagName.removePrefix("v").removePrefix("V")
                if (latestVersion.isBlank()) {
                    return@withContext UpdateState.Error("Invalid release metadata")
                }

                val assets = json.optJSONArray("assets")
                var apkUrl: String? = null
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.getJSONObject(i)
                        val name = asset.optString("name", "")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = asset.optString("browser_download_url", "")
                            break
                        }
                    }
                }

                if (apkUrl.isNullOrBlank()) {
                    return@withContext UpdateState.Error("No APK attached to release $tagName")
                }

                if (isNewerVersion(latestVersion, BuildConfig.VERSION_NAME)) {
                    UpdateState.Available(latestVersion = latestVersion, downloadUrl = apkUrl)
                } else {
                    UpdateState.UpToDate(currentVersion = BuildConfig.VERSION_NAME)
                }
            }
        } catch (e: Exception) {
            UpdateState.Error(e.message ?: "Unable to reach GitHub")
        }
    }

    suspend fun downloadApk(
        latestVersion: String,
        downloadUrl: String,
        onProgress: (Int) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val outFile = File(updatesDir, "GTV-Home-$latestVersion.apk")

            val request = Request.Builder()
                .url(downloadUrl)
                .header("User-Agent", "GTVHome/${BuildConfig.VERSION_NAME}")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Download failed (HTTP ${response.code})")
                }
                val body = response.body ?: error("Empty download response")
                val totalBytes = body.contentLength()

                body.byteStream().use { input ->
                    FileOutputStream(outFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var downloaded = 0L
                        var lastPercent = -1
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0) {
                                val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                if (pct != lastPercent) {
                                    lastPercent = pct
                                    onProgress(pct)
                                }
                            }
                        }
                    }
                }
            }
            outFile
        }
    }

    fun launchInstaller(apkFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }

    companion object {
        private const val LATEST_RELEASE_API =
            "https://api.github.com/repos/hoffman259/GTV-Home/releases/latest"

        fun isNewerVersion(latest: String, current: String): Boolean {
            val latestParts = latest.split(".").map { it.toIntOrNull() ?: 0 }
            val currentParts = current.split(".").map { it.toIntOrNull() ?: 0 }
            val maxLen = maxOf(latestParts.size, currentParts.size)
            for (i in 0 until maxLen) {
                val l = latestParts.getOrElse(i) { 0 }
                val c = currentParts.getOrElse(i) { 0 }
                if (l != c) return l > c
            }
            return false
        }
    }
}
