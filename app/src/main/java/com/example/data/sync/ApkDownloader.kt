package com.example.data.sync

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class ApkDownloadProgress(
    val downloadedBytes: Long,
    val totalBytes: Long,
    val percent: Int
)

sealed interface ApkDownloadResult {
    data class Verified(
        val apkFile: File,
        val sha256: String,
        val sizeBytes: Long
    ) : ApkDownloadResult

    data class Failed(val error: ApkDownloadFailure) : ApkDownloadResult
}

sealed interface ApkDownloadFailure {
    data object NetworkOffline : ApkDownloadFailure
    data object Timeout : ApkDownloadFailure
    data class HttpError(val code: Int) : ApkDownloadFailure
    data class InsufficientStorage(val requiredBytes: Long, val availableBytes: Long) : ApkDownloadFailure
    data class IncompleteDownload(val downloadedBytes: Long, val expectedBytes: Long) : ApkDownloadFailure
    data class ChecksumMismatch(val expectedSha256: String, val actualSha256: String) : ApkDownloadFailure
    data class InvalidInput(val reason: String) : ApkDownloadFailure
    data object Cancelled : ApkDownloadFailure
    data class Unexpected(val message: String) : ApkDownloadFailure
}

/**
 * Downloads a release APK into an isolated cache directory, tracks progress, verifies size and SHA-256,
 * and ensures partial or corrupted files are always deleted.
 */
class ApkDownloader(
    private val updatesDirectory: File,
    private val client: OkHttpClient = defaultDownloadClient(),
    private val allowLocalhostUrlsForTests: Boolean = false
) {
    constructor(
        context: Context,
        client: OkHttpClient = defaultDownloadClient(),
        allowLocalhostUrlsForTests: Boolean = false
    ) : this(
        updatesDirectory = defaultUpdatesDir(context),
        client = client,
        allowLocalhostUrlsForTests = allowLocalhostUrlsForTests
    )

    suspend fun downloadAndVerify(
        release: ValidatedReleaseUpdate,
        onProgress: (ApkDownloadProgress) -> Unit = {},
        onVerifying: () -> Unit = {}
    ): ApkDownloadResult = withContext(Dispatchers.IO) {
        val expectedSha = ReleaseMetadataParser.normalizeSha256(release.sha256)
            ?: return@withContext ApkDownloadResult.Failed(
                ApkDownloadFailure.InvalidInput("Trusted SHA-256 digest is missing or malformed.")
            )

        if (!ReleaseMetadataParser.isSafeApkAssetName(release.apkAssetName)) {
            return@withContext ApkDownloadResult.Failed(
                ApkDownloadFailure.InvalidInput("Invalid APK asset filename.")
            )
        }

        val trustedUrl = GitHubRepositoryConfig.validateTrustedHttpsUrl(
            url = release.apkDownloadUrl,
            allowCustomLocalhostForTests = allowLocalhostUrlsForTests,
            isApiEndpoint = false
        ) ?: return@withContext ApkDownloadResult.Failed(
            ApkDownloadFailure.InvalidInput("APK download URL must use HTTPS on a trusted GitHub host.")
        )

        if (!updatesDirectory.exists() && !updatesDirectory.mkdirs()) {
            return@withContext ApkDownloadResult.Failed(
                ApkDownloadFailure.Unexpected("Unable to create cache directory for updates.")
            )
        }

        cleanupObsoleteFiles(keepFileName = null)

        val safeName = release.apkAssetName.trim()
        val tempFile = File(updatesDirectory, "$safeName.tmp")
        val finalFile = File(updatesDirectory, safeName)
        tempFile.delete()
        finalFile.delete()

        if (release.expectedSizeBytes > 0L) {
            val available = updatesDirectory.usableSpace
            val requiredWithBuffer = release.expectedSizeBytes + STORAGE_SAFETY_BUFFER_BYTES
            if (available in 1 until requiredWithBuffer) {
                return@withContext ApkDownloadResult.Failed(
                    ApkDownloadFailure.InsufficientStorage(
                        requiredBytes = release.expectedSizeBytes,
                        availableBytes = available
                    )
                )
            }
        }

        try {
            val initialRequest = Request.Builder()
                .url(trustedUrl)
                .header("User-Agent", "NetVivaPro-Android")
                .header("Accept", "application/vnd.android.package-archive, application/octet-stream")
                .build()

            executeWithTrustedRedirects(initialRequest).use { response ->
                if (!response.isSuccessful) {
                    return@withContext ApkDownloadResult.Failed(ApkDownloadFailure.HttpError(response.code))
                }

                val body = response.body
                    ?: return@withContext ApkDownloadResult.Failed(
                        ApkDownloadFailure.IncompleteDownload(0L, release.expectedSizeBytes)
                    )

                val headerLength = body.contentLength()
                val expectedBytes = when {
                    release.expectedSizeBytes > 0L -> release.expectedSizeBytes
                    headerLength > 0L -> headerLength
                    else -> -1L
                }

                if (expectedBytes > 0L) {
                    val available = updatesDirectory.usableSpace
                    val requiredWithBuffer = expectedBytes + STORAGE_SAFETY_BUFFER_BYTES
                    if (available in 1 until requiredWithBuffer) {
                        return@withContext ApkDownloadResult.Failed(
                            ApkDownloadFailure.InsufficientStorage(
                                requiredBytes = expectedBytes,
                                availableBytes = available
                            )
                        )
                    }
                }

                val digest = MessageDigest.getInstance("SHA-256")
                val buffer = ByteArray(STREAM_BUFFER_SIZE)
                var totalRead = 0L
                var lastReportedPercent = -1

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            totalRead += read

                            val percent = if (expectedBytes > 0L) {
                                ((totalRead * 100L) / expectedBytes).toInt().coerceIn(0, 100)
                            } else {
                                -1
                            }
                            if (percent != lastReportedPercent || totalRead == expectedBytes) {
                                lastReportedPercent = percent
                                onProgress(
                                    ApkDownloadProgress(
                                        downloadedBytes = totalRead,
                                        totalBytes = expectedBytes,
                                        percent = percent.coerceAtLeast(0)
                                    )
                                )
                            }
                        }
                        output.flush()
                    }
                }

                if (totalRead <= 0L) {
                    tempFile.delete()
                    return@withContext ApkDownloadResult.Failed(
                        ApkDownloadFailure.IncompleteDownload(totalRead, expectedBytes)
                    )
                }

                if (headerLength > 0L && totalRead != headerLength) {
                    tempFile.delete()
                    return@withContext ApkDownloadResult.Failed(
                        ApkDownloadFailure.IncompleteDownload(totalRead, headerLength)
                    )
                }

                if (release.expectedSizeBytes > 0L && totalRead != release.expectedSizeBytes) {
                    tempFile.delete()
                    return@withContext ApkDownloadResult.Failed(
                        ApkDownloadFailure.IncompleteDownload(totalRead, release.expectedSizeBytes)
                    )
                }

                onVerifying()

                val actualSha = digest.digest().joinToString("") { byte -> "%02x".format(byte) }
                if (!constantTimeEquals(expectedSha, actualSha)) {
                    tempFile.delete()
                    return@withContext ApkDownloadResult.Failed(
                        ApkDownloadFailure.ChecksumMismatch(expectedSha, actualSha)
                    )
                }

                if (!tempFile.renameTo(finalFile)) {
                    tempFile.copyTo(finalFile, overwrite = true)
                    tempFile.delete()
                }

                ApkDownloadResult.Verified(
                    apkFile = finalFile,
                    sha256 = actualSha,
                    sizeBytes = totalRead
                )
            }
        } catch (e: CancellationException) {
            tempFile.delete()
            finalFile.delete()
            throw e
        } catch (e: SocketTimeoutException) {
            tempFile.delete()
            ApkDownloadResult.Failed(ApkDownloadFailure.Timeout)
        } catch (e: UnknownHostException) {
            tempFile.delete()
            ApkDownloadResult.Failed(ApkDownloadFailure.NetworkOffline)
        } catch (e: ConnectException) {
            tempFile.delete()
            ApkDownloadResult.Failed(ApkDownloadFailure.NetworkOffline)
        } catch (e: NoRouteToHostException) {
            tempFile.delete()
            ApkDownloadResult.Failed(ApkDownloadFailure.NetworkOffline)
        } catch (e: IOException) {
            tempFile.delete()
            val message = e.message.orEmpty()
            if (message.contains("ENOSPC", ignoreCase = true) || message.contains("No space", ignoreCase = true)) {
                ApkDownloadResult.Failed(
                    ApkDownloadFailure.InsufficientStorage(
                        requiredBytes = release.expectedSizeBytes.coerceAtLeast(0L),
                        availableBytes = updatesDirectory.usableSpace
                    )
                )
            } else {
                ApkDownloadResult.Failed(ApkDownloadFailure.NetworkOffline)
            }
        } catch (e: SecurityException) {
            tempFile.delete()
            ApkDownloadResult.Failed(ApkDownloadFailure.InvalidInput(e.localizedMessage ?: "Untrusted redirect host."))
        } catch (e: Exception) {
            tempFile.delete()
            ApkDownloadResult.Failed(
                ApkDownloadFailure.Unexpected(e.localizedMessage ?: "APK download failed.")
            )
        }
    }

    fun cleanupObsoleteFiles(keepFileName: String? = null) {
        if (!updatesDirectory.exists()) return
        updatesDirectory.listFiles()?.forEach { file ->
            if (file.isFile && file.name != keepFileName) {
                file.delete()
            }
        }
    }

    private fun executeWithTrustedRedirects(initialRequest: Request): Response {
        var currentRequest = initialRequest
        var hops = 0
        while (true) {
            val response = client.newCall(currentRequest).execute()
            if (response.code in REDIRECT_CODES && hops < MAX_REDIRECT_HOPS) {
                val location = response.header("Location")
                response.close()
                if (location.isNullOrBlank()) {
                    throw IOException("Missing redirect location.")
                }
                val resolved = currentRequest.url.resolve(location)
                    ?: throw IOException("Malformed redirect URL.")
                val trustedTarget = GitHubRepositoryConfig.validateTrustedHttpsUrl(
                    url = resolved.toString(),
                    allowCustomLocalhostForTests = allowLocalhostUrlsForTests,
                    isApiEndpoint = false
                ) ?: throw SecurityException("Blocked redirect to untrusted host: ${resolved.host}")
                currentRequest = Request.Builder()
                    .url(trustedTarget)
                    .header("User-Agent", "NetVivaPro-Android")
                    .build()
                hops++
                continue
            }
            return response
        }
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }

    companion object {
        private const val STREAM_BUFFER_SIZE = 16 * 1024
        private const val STORAGE_SAFETY_BUFFER_BYTES = 5L * 1024L * 1024L
        private const val MAX_REDIRECT_HOPS = 5
        private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)

        fun defaultUpdatesDir(context: Context): File = File(context.cacheDir, "apk_updates")

        fun defaultDownloadClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }
}
