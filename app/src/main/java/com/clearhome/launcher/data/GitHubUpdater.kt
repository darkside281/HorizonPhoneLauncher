package com.clearhome.launcher.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class ReleaseChangelogEntry(
    val tagName: String,
    val publishedDate: String,
    val body: String,
    val isNewerThanInstalled: Boolean,
)

data class GitHubReleaseInfo(
    val tagName: String,
    val releaseName: String,
    val notes: String,
    val apkName: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val assetUpdatedAtMs: Long,
    val htmlUrl: String,
    val isUpdateAvailable: Boolean,
    val missedReleaseCount: Int = 1,
    val fullChangelog: List<ReleaseChangelogEntry> = emptyList(),
)

object GitHubUpdater {
    private const val LATEST_RELEASE_API_URL =
        "https://api.github.com/repos/darkside281/HorizonPhoneLauncher/releases/latest"
    private const val RELEASES_API_URL =
        "https://api.github.com/repos/darkside281/HorizonPhoneLauncher/releases?per_page=20"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private fun fetchJsonText(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 12_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "HorizonPhoneLauncher")
        }
        val code = connection.responseCode
        if (code !in 200..299) {
            connection.disconnect()
            throw IllegalStateException("GitHub returned HTTP $code")
        }
        return connection.inputStream.bufferedReader().use { it.readText() }.also {
            connection.disconnect()
        }
    }

    fun checkLatestRelease(context: Context): Result<GitHubReleaseInfo> {
        return runCatching {
            val pkgInfo = runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
            val currentVersion = pkgInfo?.versionName.orEmpty().ifBlank { "1.0.14" }
            val installedTimeMs = pkgInfo?.lastUpdateTime ?: 0L

            val allReleases = buildList {
                val seenTags = mutableSetOf<String>()
                runCatching {
                    val latestObj = json.parseToJsonElement(fetchJsonText(LATEST_RELEASE_API_URL)).jsonObject
                    val tag = latestObj["tag_name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    if (tag.isNotBlank() && seenTags.add(tag)) add(latestObj)
                }
                runCatching {
                    json.parseToJsonElement(fetchJsonText(RELEASES_API_URL)).jsonArray.forEach { el ->
                        val obj = el.jsonObject
                        val tag = obj["tag_name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        if (tag.isNotBlank() && seenTags.add(tag)) add(obj)
                    }
                }
            }.filter { it["draft"]?.jsonPrimitive?.booleanOrNull != true }
                .sortedWith { a, b ->
                    val tagA = a["tag_name"]?.jsonPrimitive?.contentOrNull.orEmpty().trim().removePrefix("v").removePrefix("V")
                    val tagB = b["tag_name"]?.jsonPrimitive?.contentOrNull.orEmpty().trim().removePrefix("v").removePrefix("V")
                    compareSemver(tagB, tagA) // newest first
                }

            val latestWithApk = allReleases.firstOrNull { obj ->
                obj["assets"]?.jsonArray?.any { asset ->
                    asset.jsonObject["name"]?.jsonPrimitive?.contentOrNull?.endsWith(".apk", ignoreCase = true) == true
                } == true
            } ?: throw IllegalStateException("No APK release found on GitHub.")

            val assets = latestWithApk["assets"]!!.jsonArray
            val apkAsset = assets.map { it.jsonObject }.first { asset ->
                asset["name"]?.jsonPrimitive?.contentOrNull?.endsWith(".apk", ignoreCase = true) == true
            }

            val tagName = latestWithApk["tag_name"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val releaseName = latestWithApk["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: tagName
            val latestNotes = latestWithApk["body"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
            val htmlUrl = latestWithApk["html_url"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val apkName = apkAsset["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val downloadUrl = apkAsset["browser_download_url"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val sizeBytes = apkAsset["size"]?.jsonPrimitive?.longOrNull ?: 0L
            val updatedAtIso = apkAsset["updated_at"]?.jsonPrimitive?.contentOrNull
                ?: latestWithApk["published_at"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val assetUpdatedAtMs = parseIsoUtcMillis(updatedAtIso)

            val isNewer = isRemoteNewer(
                currentVersion = currentVersion,
                remoteTag = tagName,
                installedTimeMs = installedTimeMs,
                assetUpdatedAtMs = assetUpdatedAtMs,
            )

            val curNorm = currentVersion.trim().removePrefix("v").removePrefix("V")
            val dateFmt = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
            val fullChangelog = allReleases.mapNotNull { obj ->
                val rTag = obj["tag_name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val rBody = obj["body"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
                if (rTag.isBlank()) return@mapNotNull null
                val rNorm = rTag.trim().removePrefix("v").removePrefix("V")
                val pubIso = obj["published_at"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val pubMs = parseIsoUtcMillis(pubIso)
                val pubDate = if (pubMs > 0L) dateFmt.format(java.util.Date(pubMs)) else ""
                ReleaseChangelogEntry(
                    tagName = rTag,
                    publishedDate = pubDate,
                    body = rBody.ifBlank { "Bug fixes and improvements." },
                    isNewerThanInstalled = rNorm.isNotBlank() && compareSemver(curNorm, rNorm) < 0,
                )
            }

            // Collect combined changelog for every release newer than the currently installed version
            val newerEntries = if (isNewer) fullChangelog.filter { it.isNewerThanInstalled } else emptyList()

            val combinedNotes = if (newerEntries.size > 1) {
                newerEntries.joinToString("\n\n") { entry ->
                    "## ${entry.tagName}\n${entry.body}"
                }.ifBlank { latestNotes }
            } else {
                latestNotes
            }

            GitHubReleaseInfo(
                tagName = tagName,
                releaseName = releaseName,
                notes = combinedNotes,
                apkName = apkName,
                apkDownloadUrl = downloadUrl,
                apkSizeBytes = sizeBytes,
                assetUpdatedAtMs = assetUpdatedAtMs,
                htmlUrl = htmlUrl,
                isUpdateAvailable = isNewer,
                missedReleaseCount = newerEntries.size.coerceAtLeast(1),
                fullChangelog = fullChangelog,
            )
        }
    }

    fun downloadApk(
        context: Context,
        release: GitHubReleaseInfo,
        onProgress: (pct: Int, downloadedBytes: Long, totalBytes: Long) -> Unit,
    ): Result<File> {
        return runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            updatesDir.listFiles()?.forEach { runCatching { it.delete() } }
            val partFile = File(updatesDir, "HorizonPhoneLauncher-update.apk.part")
            val outFile = File(updatesDir, "HorizonPhoneLauncher-update.apk")

            var currentUrl = release.apkDownloadUrl
            var connection: HttpURLConnection? = null
            var hops = 0
            while (hops < 5) {
                val parsedUrl = URL(currentUrl)
                val host = parsedUrl.host.lowercase()
                if (!parsedUrl.protocol.equals("https", ignoreCase = true) || !isAllowedGitHubHost(host)) {
                    throw SecurityException("Blocked untrusted download host: $host")
                }
                val conn = (parsedUrl.openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    setRequestProperty("User-Agent", "HorizonPhoneLauncher")
                }
                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")
                    conn.disconnect()
                    if (location.isNullOrBlank()) throw IllegalStateException("Redirect missing Location")
                    currentUrl = URL(parsedUrl, location).toString()
                    hops++
                } else {
                    if (code !in 200..299) {
                        conn.disconnect()
                        throw IllegalStateException("Download failed (HTTP $code)")
                    }
                    connection = conn
                    break
                }
            }
            val activeConn = connection ?: throw IllegalStateException("Too many redirects")

            val totalBytes = activeConn.contentLengthLong.takeIf { it > 0L } ?: release.apkSizeBytes
            var downloaded = 0L
            var lastReported = -1

            activeConn.inputStream.use { input ->
                partFile.outputStream().use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (totalBytes > 0L) {
                            val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            if (pct != lastReported) {
                                lastReported = pct
                                onProgress(pct, downloaded, totalBytes)
                            }
                        }
                    }
                }
            }
            activeConn.disconnect()

            if (partFile.length() < 100_000L || (release.apkSizeBytes > 0L && partFile.length() != release.apkSizeBytes)) {
                partFile.delete()
                throw IllegalStateException("Downloaded APK was incomplete (${partFile.length()} / ${release.apkSizeBytes} bytes)")
            }
            if (!verifyApkSignatureMatchesCurrentApp(context, partFile)) {
                partFile.delete()
                throw SecurityException("Downloaded APK signing certificate does not match the installed app")
            }
            if (!partFile.renameTo(outFile)) {
                partFile.copyTo(outFile, overwrite = true)
                partFile.delete()
            }
            onProgress(100, outFile.length(), outFile.length())
            outFile
        }
    }

    fun canInstallPackages(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()
    }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(permIntent) }
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): Boolean {
        if (!canInstallPackages(context)) {
            openInstallPermissionSettings(context)
            return false
        }

        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return runCatching {
            context.startActivity(installIntent)
            true
        }.getOrDefault(false)
    }

    private fun isRemoteNewer(
        currentVersion: String,
        remoteTag: String,
        installedTimeMs: Long,
        assetUpdatedAtMs: Long,
    ): Boolean {
        val curNorm = currentVersion.trim().removePrefix("v").removePrefix("V")
        val remNorm = remoteTag.trim().removePrefix("v").removePrefix("V")
        if (remNorm.isBlank()) return false

        val cmp = compareSemver(curNorm, remNorm)
        if (cmp < 0) return true
        if (cmp > 0) return false

        // Same version tag (e.g. rolling v1.0-beta): check if the uploaded APK asset is newer than installed APK
        return installedTimeMs > 0L && assetUpdatedAtMs > (installedTimeMs + 120_000L)
    }

    private fun compareSemver(a: String, b: String): Int {
        val aBase = a.substringBefore('-')
        val bBase = b.substringBefore('-')
        val aParts = aBase.split('.').map { it.toIntOrNull() ?: 0 }
        val bParts = bBase.split('.').map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(aParts.size, bParts.size)
        for (i in 0 until maxLen) {
            val av = aParts.getOrElse(i) { 0 }
            val bv = bParts.getOrElse(i) { 0 }
            if (av != bv) return av.compareTo(bv)
        }
        val aPre = a.contains('-')
        val bPre = b.contains('-')
        if (aPre != bPre) return if (aPre) -1 else 1 // 1.0-beta < 1.0
        return a.compareTo(b, ignoreCase = true)
    }

    private fun isAllowedGitHubHost(host: String): Boolean {
        return host == "github.com" ||
            host.endsWith(".github.com") ||
            host == "githubusercontent.com" ||
            host.endsWith(".githubusercontent.com")
    }

    private fun verifyApkSignatureMatchesCurrentApp(context: Context, apkFile: File): Boolean {
        return runCatching {
            val pm = context.packageManager
            val installedInfo = pm.getPackageInfo(
                context.packageName,
                android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES,
            )
            val archiveInfo = pm.getPackageArchiveInfo(
                apkFile.absolutePath,
                android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES,
            ) ?: return false
            if (archiveInfo.packageName != context.packageName) return false

            val installedSigs = installedInfo.signingInfo?.apkContentsSigners
                ?.map { it.toCharsString() }?.toSet().orEmpty()
            val archiveSigs = archiveInfo.signingInfo?.apkContentsSigners
                ?.map { it.toCharsString() }?.toSet().orEmpty()
            installedSigs.isNotEmpty() && installedSigs == archiveSigs
        }.getOrDefault(false)
    }

    private fun parseIsoUtcMillis(iso: String): Long {
        if (iso.isBlank()) return 0L
        return runCatching {
            java.time.Instant.parse(iso.trim()).toEpochMilli()
        }.getOrDefault(0L)
    }
}
