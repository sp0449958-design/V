package com.example.services

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseUpdateInfo(
    val latestVersion: String,
    val isUpdateAvailable: Boolean,
    val releaseDate: String,
    val releaseNotes: String,
    val apkDownloadUrl: String?,
    val apkSizeMb: Float?,
    val sha256Hint: String?
)

sealed interface UpdateCheckResult {
    data object NotConfigured : UpdateCheckResult
    data class Success(val info: ReleaseUpdateInfo) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

object VirgoUpdateChecker {

    suspend fun checkGitHubRelease(repoSlug: String, currentVersion: String): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            val cleanRepo = repoSlug.trim().removePrefix("https://github.com/").trim('/')
            if (cleanRepo.isBlank() || !cleanRepo.contains('/')) {
                return@withContext UpdateCheckResult.NotConfigured
            }
            if (!Regex("^[A-Za-z0-9._-]+/[A-Za-z0-9._-]+$").matches(cleanRepo)) {
                return@withContext UpdateCheckResult.Error(
                    "Invalid repository format. Use owner/repository (for example: myname/virgo-ai)."
                )
            }
            val endpoint = URL("https://api.github.com/repos/$cleanRepo/releases/latest")
            val conn = (endpoint.openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 12_000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "VIRGO-AI-Android/$currentVersion")
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    return@withContext UpdateCheckResult.Error(
                        "Release server returned HTTP $code. Confirm the repository has a published GitHub Release."
                    )
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                val tag = json.optString("tag_name").removePrefix("v").removePrefix("V").trim()
                val published = json.optString("published_at").take(10)
                val notes = json.optString("body").ifBlank { "No release notes provided." }

                val assets = json.optJSONArray("assets")
                var apkUrl: String? = null
                var apkSizeMb: Float? = null
                var shaHint: String? = null

                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val a = assets.optJSONObject(i) ?: continue
                        val name = a.optString("name")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            val url = a.optString("browser_download_url")
                            if (url.startsWith("https://")) {
                                apkUrl = url
                                val bytes = a.optLong("size", 0L)
                                if (bytes > 0L) apkSizeMb = bytes / (1024f * 1024f)
                                val digest = a.optString("digest")
                                if (digest.isNotBlank()) shaHint = digest
                            }
                            break
                        }
                    }
                }
                if (shaHint == null) {
                    val match = Regex("([a-fA-F0-9]{64})").find(notes)
                    shaHint = match?.groupValues?.getOrNull(1)
                }

                UpdateCheckResult.Success(
                    ReleaseUpdateInfo(
                        latestVersion = tag.ifBlank { currentVersion },
                        isUpdateAvailable = isNewerVersion(tag, currentVersion),
                        releaseDate = published.ifBlank { "Unknown" },
                        releaseNotes = notes,
                        apkDownloadUrl = apkUrl,
                        apkSizeMb = apkSizeMb,
                        sha256Hint = shaHint
                    )
                )
            } catch (e: Exception) {
                UpdateCheckResult.Error(
                    "Could not check updates: ${e.localizedMessage ?: "Network unavailable."}"
                )
            } finally {
                conn.disconnect()
            }
        }

    internal fun isNewerVersion(remote: String, local: String): Boolean {
        val rParts = remote.split(".").mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
        val lParts = local.split(".").mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
        if (rParts.isEmpty()) return false
        val max = maxOf(rParts.size, lParts.size)
        for (i in 0 until max) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r != l) return r > l
        }
        return false
    }
}
