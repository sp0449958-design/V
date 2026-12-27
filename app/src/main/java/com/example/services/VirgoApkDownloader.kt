package com.example.services

import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

sealed interface ApkDownloadState {
    data object Idle : ApkDownloadState
    data class Downloading(
        val progressPercent: Int,
        val downloadedMb: Float,
        val totalMb: Float
    ) : ApkDownloadState
    data class Completed(
        val filePath: String,
        val fileName: String,
        val sha256: String,
        val checksumVerified: Boolean?
    ) : ApkDownloadState
    data class Failed(val message: String) : ApkDownloadState
    data object Cancelled : ApkDownloadState
}

data class ExportedApkResult(
    val filePath: String,
    val fileName: String,
    val sizeMb: Float,
    val sha256: String,
    val savedToPublicDownloads: Boolean
)

object VirgoApkDownloader {

    /**
     * Real HTTPS streaming APK downloader with Range resume support, storage check, and SHA-256 verification.
     * Never simulates progress or downloads from non-HTTPS URLs.
     */
    suspend fun downloadApk(
        context: Context,
        httpsUrl: String,
        versionName: String,
        expectedSha256: String?,
        onProgress: (ApkDownloadState.Downloading) -> Unit
    ): ApkDownloadState = withContext(Dispatchers.IO) {
        if (!httpsUrl.startsWith("https://")) {
            return@withContext ApkDownloadState.Failed("Only verified HTTPS APK links are allowed.")
        }

        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
        if (!dir.exists()) dir.mkdirs()

        val fileName = "VIRGO-AI-v${versionName.replace(Regex("[^A-Za-z0-9._-]"), "_")}.apk"
        val partialFile = File(dir, "$fileName.part")
        val finalFile = File(dir, fileName)

        // Check available space (require at least 50 MB buffer)
        val freeBytes = runCatching { StatFs(dir.path).availableBytes }.getOrDefault(0L)
        if (freeBytes in 1L..(50L * 1024L * 1024L)) {
            return@withContext ApkDownloadState.Failed("Insufficient storage space (at least 50 MB free recommended).")
        }

        var existingBytes = if (partialFile.exists()) partialFile.length() else 0L
        val conn = (URL(httpsUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 20_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "VIRGO-AI-Updater/1.1")
            if (existingBytes > 0L) {
                setRequestProperty("Range", "bytes=$existingBytes-")
            }
        }

        try {
            val code = conn.responseCode
            val resumeAccepted = code == HttpURLConnection.HTTP_PARTIAL
            if (code != HttpURLConnection.HTTP_OK && !resumeAccepted) {
                return@withContext ApkDownloadState.Failed("Server returned HTTP $code while downloading APK.")
            }
            if (!resumeAccepted && existingBytes > 0L) {
                existingBytes = 0L
                partialFile.delete()
            }

            val contentLen = conn.contentLengthLong.takeIf { it > 0L } ?: 0L
            val totalBytes = if (resumeAccepted && contentLen > 0L) existingBytes + contentLen else contentLen

            var downloaded = existingBytes
            val buffer = ByteArray(16 * 1024)

            conn.inputStream.use { input ->
                RandomAccessFile(partialFile, "rw").use { raf ->
                    if (resumeAccepted) raf.seek(existingBytes) else raf.setLength(0L)
                    var read = input.read(buffer)
                    var lastEmit = 0L
                    while (read != -1) {
                        coroutineContext.ensureActive()
                        raf.write(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastEmit > 120L) {
                            lastEmit = now
                            val pct = if (totalBytes > 0L) ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100) else 0
                            onProgress(
                                ApkDownloadState.Downloading(
                                    progressPercent = pct,
                                    downloadedMb = downloaded / (1024f * 1024f),
                                    totalMb = totalBytes / (1024f * 1024f)
                                )
                            )
                        }
                        read = input.read(buffer)
                    }
                }
            }

            if (finalFile.exists()) finalFile.delete()
            if (!partialFile.renameTo(finalFile)) {
                partialFile.copyTo(finalFile, overwrite = true)
                partialFile.delete()
            }

            val actualSha = computeSha256(finalFile)
            val normalizedExpected = expectedSha256
                ?.removePrefix("sha256:")
                ?.trim()
                ?.lowercase()
                ?.takeIf { Regex("^[a-f0-9]{64}$").matches(it) }

            val verified = normalizedExpected?.let { it == actualSha }
            if (verified == false) {
                finalFile.delete()
                return@withContext ApkDownloadState.Failed(
                    "SHA-256 verification failed! The downloaded file was removed for your safety."
                )
            }

            ApkDownloadState.Completed(
                filePath = finalFile.absolutePath,
                fileName = fileName,
                sha256 = actualSha,
                checksumVerified = verified
            )
        } catch (e: CancellationException) {
            ApkDownloadState.Cancelled
        } catch (e: Exception) {
            ApkDownloadState.Failed("Download failed: ${e.localizedMessage ?: "Network interrupted."}")
        } finally {
            conn.disconnect()
        }
    }

    fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(16 * 1024)
            var r = input.read(buf)
            while (r != -1) {
                digest.update(buf, 0, r)
                r = input.read(buf)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    /**
     * Opens the verified APK using Android's FileProvider and package installer confirmation screen.
     * Never bypasses OS installation security.
     */
    fun launchInstaller(context: Context, filePath: String): ActionResult {
        val file = File(filePath)
        if (!file.exists()) return ActionResult(false, "Downloaded APK file was not found.")
        return runCatching {
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ActionResult(true, "Opening Android installer — please confirm to install.")
        }.getOrElse {
            ActionResult(false, "Could not launch installer: ${it.localizedMessage ?: "Allow installing apps in Settings."}")
        }
    }

    /**
     * Copies the real currently installed VIRGO AI APK from applicationInfo.sourceDir
     * into app storage (for FileProvider sharing/install) AND into the public Downloads
     * folder via MediaStore.Downloads on Android 10+ (zero broad storage permissions).
     */
    suspend fun exportInstalledApk(context: Context): Result<ExportedApkResult> = withContext(Dispatchers.IO) {
        runCatching {
            val sourcePath = context.applicationInfo.sourceDir
            val sourceFile = File(sourcePath)
            if (!sourceFile.exists() || sourceFile.length() == 0L) {
                error("Could not locate the installed APK on this device.")
            }

            val safeVersion = BuildConfig.VERSION_NAME.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val fileName = "VIRGO-AI-v$safeVersion.apk"
            val appDownloads = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
            if (!appDownloads.exists()) appDownloads.mkdirs()
            val outFile = File(appDownloads, fileName)
            sourceFile.copyTo(outFile, overwrite = true)

            var savedPublic = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                savedPublic = runCatching {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                        put(MediaStore.Downloads.MIME_TYPE, "application/vnd.android.package-archive")
                        put(MediaStore.Downloads.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: return@runCatching false
                    resolver.openOutputStream(uri)?.use { out ->
                        outFile.inputStream().use { input -> input.copyTo(out) }
                    } ?: return@runCatching false
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    true
                }.getOrDefault(false)
            }

            val sha = computeSha256(outFile)
            ExportedApkResult(
                filePath = outFile.absolutePath,
                fileName = fileName,
                sizeMb = outFile.length() / (1024f * 1024f),
                sha256 = sha,
                savedToPublicDownloads = savedPublic
            )
        }
    }

    fun shareApk(context: Context, filePath: String): ActionResult {
        val file = File(filePath)
        if (!file.exists()) return ActionResult(false, "APK file not found.")
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.android.package-archive"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, file.name)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(sendIntent, "Share VIRGO AI APK").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            ActionResult(true, "Opening share sheet for ${file.name}.")
        }.getOrElse {
            ActionResult(false, "Could not share APK: ${it.localizedMessage ?: "Try again."}")
        }
    }

    fun openDownloadsFolder(context: Context): ActionResult = runCatching {
        val intent = Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        ActionResult(true, "Opening Downloads folder.")
    }.getOrElse {
        ActionResult(false, "Could not open Downloads app automatically — check your Files app.")
    }
}
