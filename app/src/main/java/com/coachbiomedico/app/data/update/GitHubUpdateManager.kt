package com.coachbiomedico.app.data.update

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.coachbiomedico.app.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class GitHubAssetDto(
    val name: String,
    @SerialName("browser_download_url") val downloadUrl: String
)

@Serializable
data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String,
    val name: String = "",
    val body: String = "",
    val assets: List<GitHubAssetDto> = emptyList()
)

data class AppUpdateInfo(
    val latestVersion: String,
    val currentVersion: String,
    val isUpdateAvailable: Boolean,
    val releaseNotes: String,
    val apkDownloadUrl: String?
)

@Singleton
class GitHubUpdateManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val json: Json
) {

    suspend fun checkLatestRelease(): Result<AppUpdateInfo> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(LATEST_RELEASE_URL)
            .addHeader("Accept", "application/vnd.github+json")
            .addHeader("User-Agent", "Biomedicoach-Android/${BuildConfig.VERSION_NAME}")
            .get()
            .build()

        runCatching {
            okHttpClient.newCall(request).execute().use { response ->
                if (response.code == 404) {
                    return@runCatching AppUpdateInfo(
                        latestVersion = BuildConfig.VERSION_NAME,
                        currentVersion = BuildConfig.VERSION_NAME,
                        isUpdateAvailable = false,
                        releaseNotes = "",
                        apkDownloadUrl = null
                    )
                }
                if (!response.isSuccessful) {
                    throw IllegalStateException("GitHub HTTP ${response.code}")
                }
                val raw = response.body?.string().orEmpty()
                val dto = json.decodeFromString<GitHubReleaseDto>(raw)
                val apkAsset = dto.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
                val newer = isNewerVersion(dto.tagName, BuildConfig.VERSION_NAME)
                AppUpdateInfo(
                    latestVersion = dto.tagName.removePrefix("v").removePrefix("V"),
                    currentVersion = BuildConfig.VERSION_NAME,
                    isUpdateAvailable = newer && apkAsset != null,
                    releaseNotes = dto.body.take(400),
                    apkDownloadUrl = apkAsset?.downloadUrl
                )
            }
        }
    }

    suspend fun downloadAndLaunchInstaller(downloadUrl: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val apkFile = File(updatesDir, "biomedicoach-update.apk")

            val request = Request.Builder()
                .url(downloadUrl)
                .addHeader("User-Agent", "Biomedicoach-Android/${BuildConfig.VERSION_NAME}")
                .get()
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Download HTTP ${response.code}")
                }
                val body = response.body ?: throw IllegalStateException("Empty APK response")
                apkFile.outputStream().use { out ->
                    body.byteStream().copyTo(out)
                }
            }

            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(installIntent)
        }
    }

    companion object {
        private const val LATEST_RELEASE_URL =
            "https://api.github.com/repos/oscarxaviercom/biomedicoach/releases/latest"

        fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
            val remoteParts = parseSemver(remoteTag)
            val currentParts = parseSemver(currentVersion)
            val maxLen = maxOf(remoteParts.size, currentParts.size)
            for (i in 0 until maxLen) {
                val r = remoteParts.getOrElse(i) { 0 }
                val c = currentParts.getOrElse(i) { 0 }
                if (r > c) return true
                if (r < c) return false
            }
            return false
        }

        private fun parseSemver(raw: String): List<Int> {
            val clean = raw.trim().removePrefix("v").removePrefix("V").substringBefore("-")
            return clean.split(".").map { it.toIntOrNull() ?: 0 }
        }
    }
}
