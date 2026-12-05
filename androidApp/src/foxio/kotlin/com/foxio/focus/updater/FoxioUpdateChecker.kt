/**
 *     Goodtime Productivity
 *     Copyright (C) Adrian Cotfas
 *
 *     This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.foxio.focus.updater

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.apps.adrcotfas.goodtime.app.BuildConfig
import com.apps.adrcotfas.goodtime.platform.AppUpdaterBridge
import com.apps.adrcotfas.goodtime.platform.FoxioUpdateState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest

data class ReleaseAsset(
    val name: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val sha256Digest: String? = null,
)

object FoxioUpdateVerifier {
    fun isNewerVersion(
        current: String,
        candidate: String,
    ): Boolean {
        val cur = parseSemver(current) ?: return false
        val cand = parseSemver(candidate) ?: return false
        for (i in 0 until 3) {
            if (cand.core[i] != cur.core[i]) return cand.core[i] > cur.core[i]
        }
        if (cur.preRelease != null && cand.preRelease == null) return true
        if (cur.preRelease == null && cand.preRelease != null) return false
        if (cur.preRelease != null && cand.preRelease != null) {
            return cand.preRelease > cur.preRelease
        }
        return false
    }

    private data class Semver(val core: IntArray, val preRelease: String?)

    private fun parseSemver(raw: String): Semver? {
        val trimmed = raw.trim().removePrefix("v").removePrefix("V")
        if (trimmed.isEmpty()) return null
        val hyphenIdx = trimmed.indexOf('-')
        val coreStr = if (hyphenIdx >= 0) trimmed.substring(0, hyphenIdx) else trimmed
        val pre = if (hyphenIdx >= 0) trimmed.substring(hyphenIdx + 1) else null
        val parts = coreStr.split('.').map { it.toIntOrNull() ?: return null }
        val padded = intArrayOf(parts.getOrElse(0) { 0 }, parts.getOrElse(1) { 0 }, parts.getOrElse(2) { 0 })
        return Semver(padded, pre)
    }

    fun selectBestAsset(
        assets: List<ReleaseAsset>,
        supportedAbis: List<String>,
    ): ReleaseAsset? {
        val apkAssets = assets.filter { it.name.endsWith(".apk", ignoreCase = true) }
        for (abi in supportedAbis) {
            apkAssets.firstOrNull { it.name.contains(abi, ignoreCase = true) }?.let { return it }
        }
        return apkAssets.firstOrNull { it.name.contains("universal", ignoreCase = true) }
            ?: apkAssets.firstOrNull()
    }

    fun verifyFileSha256(
        file: File,
        expectedSha256: String,
    ): Boolean {
        if (!file.exists()) return false
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { fis ->
            val buf = ByteArray(8192)
            while (true) {
                val read = fis.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        val actual = digest.digest().joinToString("") { "%02x".format(it) }
        return actual.equals(expectedSha256.trim(), ignoreCase = true)
    }

    fun verifyAndCleanupOnMismatch(
        file: File,
        expectedSha256: String,
    ): Boolean {
        val valid = verifyFileSha256(file, expectedSha256)
        if (!valid && file.exists()) {
            file.delete()
        }
        return valid
    }

    fun validateArchiveIdentity(
        expectedPackage: String,
        archivePackage: String?,
        installedSignerDigests: Set<String>,
        archiveSignerDigests: Set<String>,
    ): String? {
        if (archivePackage != expectedPackage) return null
        if (installedSignerDigests.isEmpty() || archiveSignerDigests.isEmpty()) return null
        if (archiveSignerDigests.none { it in installedSignerDigests }) {
            return null
        }
        return archivePackage
    }

    fun isAllowedDownloadUrl(url: String): Boolean = runCatching {
        val uri = URI(url.trim())
        val scheme = uri.scheme?.lowercase()
        val host = uri.host?.lowercase() ?: return false
        scheme == "https" && (host == "github.com" || host.endsWith(".githubusercontent.com"))
    }.getOrDefault(false)

    fun extractSha256ForAsset(
        releaseBody: String,
        assetName: String,
        assetDigestField: String? = null,
    ): String? {
        val digestHex =
            assetDigestField
                ?.trim()
                ?.removePrefix("sha256:")
                ?.takeIf { Regex("^[a-fA-F0-9]{64}$").matches(it) }
        if (digestHex != null) return digestHex
        val regex = Regex("([a-fA-F0-9]{64})\\s+\\*?${Regex.escape(assetName)}")
        regex.find(releaseBody)?.groupValues?.getOrNull(1)?.let { return it }
        val generic = Regex("SHA-?256:\\s*([a-fA-F0-9]{64})", RegexOption.IGNORE_CASE)
        return generic.find(releaseBody)?.groupValues?.getOrNull(1)
    }
}

class AndroidFoxioUpdaterBridge(
    private val context: Context,
    private val ioScope: CoroutineScope,
) : AppUpdaterBridge {
    private val _state = MutableStateFlow<FoxioUpdateState>(FoxioUpdateState.Idle)
    override val state: StateFlow<FoxioUpdateState> = _state.asStateFlow()
    private var downloadJob: Job? = null

    override fun checkForUpdates() {
        downloadJob?.cancel()
        deleteCachedUpdates()
        if (BuildConfig.UPDATE_REPO.isBlank()) {
            _state.value = FoxioUpdateState.Failed("Update repository is not configured.")
            return
        }
        _state.value = FoxioUpdateState.Checking
        ioScope.launch {
            runCatching {
                fetchLatestRelease()
            }.onSuccess { result ->
                _state.value = result
            }.onFailure { err ->
                _state.value = FoxioUpdateState.Failed(err.message ?: "Network error checking updates.")
            }
        }
    }

    private fun fetchLatestRelease(): FoxioUpdateState {
        val latestJson = fetchReleaseJson("https://api.github.com/repos/${BuildConfig.UPDATE_REPO}/releases/latest")
        val json =
            latestJson ?: fetchFirstReleaseFromList("https://api.github.com/repos/${BuildConfig.UPDATE_REPO}/releases?per_page=5")
                ?: return FoxioUpdateState.UpToDate(BuildConfig.VERSION_NAME)

        val tag = json.optString("tag_name")
        if (!FoxioUpdateVerifier.isNewerVersion(BuildConfig.VERSION_NAME, tag)) {
            return FoxioUpdateState.UpToDate(BuildConfig.VERSION_NAME)
        }
        val notes = json.optString("body")
        val jsonAssets = json.optJSONArray("assets")
        val assets =
            buildList {
                if (jsonAssets != null) {
                    for (i in 0 until jsonAssets.length()) {
                        val obj = jsonAssets.getJSONObject(i)
                        add(
                            ReleaseAsset(
                                name = obj.optString("name"),
                                downloadUrl = obj.optString("browser_download_url"),
                                sizeBytes = obj.optLong("size"),
                                sha256Digest = obj.optString("digest").takeIf { it.isNotBlank() && it != "null" },
                            ),
                        )
                    }
                }
            }
        val picked =
            FoxioUpdateVerifier.selectBestAsset(assets, Build.SUPPORTED_ABIS.toList())
                ?: return FoxioUpdateState.Failed("No compatible APK asset found in release $tag.")
        if (!FoxioUpdateVerifier.isAllowedDownloadUrl(picked.downloadUrl)) {
            return FoxioUpdateState.Failed("Untrusted download host for ${picked.name}.")
        }
        val expectedSha = FoxioUpdateVerifier.extractSha256ForAsset(notes, picked.name, picked.sha256Digest)
        return FoxioUpdateState.UpdateAvailable(
            latestVersion = tag,
            notes = notes,
            sizeBytes = picked.sizeBytes,
            downloadUrl = picked.downloadUrl,
            expectedSha256 = expectedSha,
        )
    }

    private fun fetchReleaseJson(endpoint: String): JSONObject? {
        val conn =
            (URL(endpoint).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Foxio-Android")
            }
        return try {
            val code = conn.responseCode
            if (code == 404) return null
            if (code !in 200..299) error("GitHub returned HTTP $code")
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            JSONObject(body)
        } finally {
            conn.disconnect()
        }
    }

    private fun fetchFirstReleaseFromList(endpoint: String): JSONObject? {
        val conn =
            (URL(endpoint).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Foxio-Android")
            }
        return try {
            val code = conn.responseCode
            if (code == 404) return null
            if (code !in 200..299) error("GitHub returned HTTP $code")
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val arr = org.json.JSONArray(body)
            for (i in 0 until arr.length()) {
                val item = arr.getJSONObject(i)
                if (!item.optBoolean("draft", false)) {
                    return item
                }
            }
            null
        } finally {
            conn.disconnect()
        }
    }

    override fun downloadAndVerify() {
        val current = _state.value as? FoxioUpdateState.UpdateAvailable ?: return
        val expectedSha = current.expectedSha256
        if (!FoxioUpdateVerifier.isAllowedDownloadUrl(current.downloadUrl)) {
            _state.value = FoxioUpdateState.Failed("Untrusted download URL.")
            return
        }
        downloadJob?.cancel()
        _state.value = FoxioUpdateState.Downloading(0f)
        downloadJob =
            ioScope.launch {
                val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
                val targetApk = File(updatesDir, "foxio-update.apk")
                if (targetApk.exists()) targetApk.delete()

                val outcome =
                    runCatching {
                        val conn = openSafeHttpsConnection(current.downloadUrl)
                        try {
                            val total = conn.contentLengthLong.coerceAtLeast(current.sizeBytes).coerceAtLeast(1L)
                            var copied = 0L
                            conn.inputStream.use { input ->
                                targetApk.outputStream().use { out ->
                                    val buf = ByteArray(16_384)
                                    while (isActive) {
                                        val n = input.read(buf)
                                        if (n <= 0) break
                                        out.write(buf, 0, n)
                                        copied += n
                                        _state.value = FoxioUpdateState.Downloading((copied.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                                    }
                                }
                            }
                        } finally {
                            conn.disconnect()
                        }

                        if (!isActive) {
                            targetApk.delete()
                            return@launch
                        }

                        val hasExpectedSha = !expectedSha.isNullOrBlank()
                        if (hasExpectedSha) {
                            val shaOk = FoxioUpdateVerifier.verifyAndCleanupOnMismatch(targetApk, expectedSha!!)
                            if (!shaOk) {
                                return@runCatching FoxioUpdateState.Failed("SHA-256 verification failed. Deleted file.")
                            }
                        }

                        if (!verifyApkIdentity(targetApk)) {
                            targetApk.delete()
                            return@runCatching FoxioUpdateState.Failed("APK package ID or signing certificate mismatch.")
                        }

                        FoxioUpdateState.ReadyToInstall(
                            apkPath = targetApk.absolutePath,
                            version = current.latestVersion,
                            shaVerified = hasExpectedSha,
                        )
                    }.getOrElse { err ->
                        if (targetApk.exists()) targetApk.delete()
                        FoxioUpdateState.Failed(err.message ?: "Download failed.")
                    }

                withContext(Dispatchers.Main.immediate) {
                    if (isActive && _state.value !is FoxioUpdateState.Idle) {
                        _state.value = outcome
                    }
                }
            }
    }

    private fun openSafeHttpsConnection(initialUrl: String): HttpURLConnection {
        var currentUrl = initialUrl
        repeat(4) {
            require(FoxioUpdateVerifier.isAllowedDownloadUrl(currentUrl)) { "Untrusted redirect target." }
            val conn =
                (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 15_000
                    readTimeout = 20_000
                    setRequestProperty("User-Agent", "Foxio-Android")
                }
            val code = conn.responseCode
            if (code in 300..399) {
                val location = conn.getHeaderField("Location").orEmpty()
                conn.disconnect()
                currentUrl = location
            } else {
                require(code in 200..299) { "Download server returned HTTP $code" }
                return conn
            }
        }
        error("Too many redirects downloading update.")
    }

    private fun deleteCachedUpdates() {
        runCatching {
            File(context.cacheDir, "updates").takeIf { it.exists() }?.listFiles()?.forEach { it.delete() }
        }
    }

    @Suppress("DEPRECATION")
    private fun verifyApkIdentity(apkFile: File): Boolean {
        val pm = context.packageManager
        val flags =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                PackageManager.GET_SIGNATURES
            }
        val archiveInfo = pm.getPackageArchiveInfo(apkFile.absolutePath, flags) ?: return false
        val installedInfo =
            runCatching { pm.getPackageInfo(context.packageName, flags) }.getOrNull() ?: return false

        val installedSigners = extractSignerDigests(installedInfo)
        val archiveSigners = extractSignerDigests(archiveInfo)
        return FoxioUpdateVerifier.validateArchiveIdentity(
            expectedPackage = context.packageName,
            archivePackage = archiveInfo.packageName,
            installedSignerDigests = installedSigners,
            archiveSignerDigests = archiveSigners,
        ) != null
    }

    @Suppress("DEPRECATION")
    private fun extractSignerDigests(pkgInfo: android.content.pm.PackageInfo): Set<String> {
        val sigs =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.signingInfo?.apkContentsSigners
            } else {
                pkgInfo.signatures
            } ?: return emptySet()
        return sigs
            .map { sig ->
                MessageDigest
                    .getInstance("SHA-256")
                    .digest(sig.toByteArray())
                    .joinToString("") { "%02x".format(it) }
            }.toSet()
    }

    override fun installVerifiedApk() {
        val ready = _state.value as? FoxioUpdateState.ReadyToInstall ?: return
        val apkFile = File(ready.apkPath)
        if (!apkFile.exists()) {
            _state.value = FoxioUpdateState.Failed("Cached APK missing.")
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            runCatching {
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}"),
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
            return
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", apkFile)
        val installIntent =
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        context.startActivity(installIntent)
        _state.value = FoxioUpdateState.Idle
    }

    override fun dismiss() {
        downloadJob?.cancel()
        downloadJob = null
        deleteCachedUpdates()
        _state.value = FoxioUpdateState.Idle
    }
}
