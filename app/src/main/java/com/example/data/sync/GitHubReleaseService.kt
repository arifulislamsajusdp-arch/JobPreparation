package com.example.data.sync

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.util.concurrent.TimeUnit

/**
 * Fetches the latest public GitHub release and validates structured release metadata.
 * Never requires a Personal Access Token and strictly validates HTTPS + GitHub hosts.
 */
class GitHubReleaseService(
    private val client: OkHttpClient = defaultOkHttpClient(),
    private val apiBaseUrl: String = GitHubRepositoryConfig.DEFAULT_API_BASE_URL,
    private val allowLocalhostUrlsForTests: Boolean = false
) {
    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val releaseAdapter = moshi.adapter(GitHubLatestReleaseDto::class.java)

    suspend fun fetchLatestUpdate(config: GitHubRepositoryConfig): ReleaseEvaluationResult =
        withContext(Dispatchers.IO) {
            val apiUrl = config.latestReleaseApiUrl(apiBaseUrl)
            val validatedApiUrl = GitHubRepositoryConfig.validateTrustedHttpsUrl(
                url = apiUrl,
                allowCustomLocalhostForTests = allowLocalhostUrlsForTests,
                isApiEndpoint = true
            ) ?: return@withContext ReleaseEvaluationResult.Failure(
                UpdateCheckFailure.Unexpected("Untrusted GitHub API endpoint.")
            )

            try {
                val request = Request.Builder()
                    .url(validatedApiUrl)
                    .header("Accept", "application/vnd.github+json")
                    .header("X-GitHub-Api-Version", "2022-11-28")
                    .header("User-Agent", "NetVivaPro-Android")
                    .header("Cache-Control", "no-cache")
                    .build()

                executeWithTrustedRedirects(request, isApiEndpoint = true).use { response ->
                    if (response.code == 404) {
                        return@withContext ReleaseEvaluationResult.NoPublishedRelease
                    }
                    if (isRateLimited(response)) {
                        val retryAfter = response.header("Retry-After")?.toLongOrNull()
                        return@withContext ReleaseEvaluationResult.Failure(
                            UpdateCheckFailure.RateLimited(retryAfter)
                        )
                    }
                    if (!response.isSuccessful) {
                        return@withContext ReleaseEvaluationResult.Failure(
                            UpdateCheckFailure.HttpError(response.code)
                        )
                    }

                    val bodyBytes = response.body?.bytes()
                        ?: return@withContext ReleaseEvaluationResult.InvalidMetadata("Empty release response.")
                    if (bodyBytes.size > MAX_RELEASE_JSON_BYTES) {
                        return@withContext ReleaseEvaluationResult.InvalidMetadata("Release response exceeded size cap.")
                    }

                    val releaseDto = runCatching {
                        releaseAdapter.fromJson(bodyBytes.toString(Charsets.UTF_8))
                    }.getOrNull()
                        ?: return@withContext ReleaseEvaluationResult.InvalidMetadata("Malformed release JSON.")

                    if (releaseDto.draft || releaseDto.prerelease || releaseDto.tagName.isBlank()) {
                        return@withContext ReleaseEvaluationResult.NoPublishedRelease
                    }

                    val metadataAsset = releaseDto.assets.firstOrNull {
                        it.name.trim().equals(ReleaseMetadataParser.METADATA_ASSET_NAME, ignoreCase = true)
                    }

                    val externalManifestJson = if (metadataAsset != null) {
                        fetchManifestAsset(metadataAsset.browserDownloadUrl)
                            ?: return@withContext ReleaseEvaluationResult.InvalidMetadata(
                                "Failed to download or validate ${ReleaseMetadataParser.METADATA_ASSET_NAME}."
                            )
                    } else {
                        null
                    }

                    ReleaseMetadataParser.evaluateRelease(
                        config = config,
                        releaseDto = releaseDto,
                        externalManifestJson = externalManifestJson,
                        allowLocalhostUrlsForTests = allowLocalhostUrlsForTests
                    )
                }
            } catch (e: SocketTimeoutException) {
                ReleaseEvaluationResult.Failure(UpdateCheckFailure.Timeout)
            } catch (e: UnknownHostException) {
                ReleaseEvaluationResult.Failure(UpdateCheckFailure.NetworkOffline)
            } catch (e: ConnectException) {
                ReleaseEvaluationResult.Failure(UpdateCheckFailure.NetworkOffline)
            } catch (e: NoRouteToHostException) {
                ReleaseEvaluationResult.Failure(UpdateCheckFailure.NetworkOffline)
            } catch (e: IOException) {
                ReleaseEvaluationResult.Failure(UpdateCheckFailure.NetworkOffline)
            } catch (e: Exception) {
                ReleaseEvaluationResult.Failure(
                    UpdateCheckFailure.Unexpected(e.localizedMessage ?: "Failed to check updates.")
                )
            }
        }

    private fun fetchManifestAsset(rawUrl: String): String? {
        val validUrl = GitHubRepositoryConfig.validateTrustedHttpsUrl(
            url = rawUrl,
            allowCustomLocalhostForTests = allowLocalhostUrlsForTests,
            isApiEndpoint = false
        ) ?: return null

        val request = Request.Builder()
            .url(validUrl)
            .header("Accept", "application/json")
            .header("User-Agent", "NetVivaPro-Android")
            .header("Cache-Control", "no-cache")
            .build()

        executeWithTrustedRedirects(request, isApiEndpoint = false).use { response ->
            if (!response.isSuccessful) return null
            val bytes = response.body?.bytes() ?: return null
            if (bytes.isEmpty() || bytes.size > MAX_METADATA_ASSET_BYTES) return null
            return bytes.toString(Charsets.UTF_8)
        }
    }

    private fun executeWithTrustedRedirects(initialRequest: Request, isApiEndpoint: Boolean): Response {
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
                    isApiEndpoint = isApiEndpoint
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

    private fun isRateLimited(response: Response): Boolean {
        if (response.code == 429) return true
        if (response.code == 403) {
            val remaining = response.header("X-RateLimit-Remaining")
            if (remaining == "0") return true
        }
        return false
    }

    companion object {
        private const val MAX_RELEASE_JSON_BYTES = 2 * 1024 * 1024
        private const val MAX_METADATA_ASSET_BYTES = 256 * 1024
        private const val MAX_REDIRECT_HOPS = 5
        private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)

        fun defaultOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }
}
