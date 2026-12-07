package com.example.data.sync

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@JsonClass(generateAdapter = true)
data class GitHubLatestReleaseDto(
    @Json(name = "tag_name") val tagName: String = "",
    val name: String = "",
    val body: String = "",
    @Json(name = "html_url") val htmlUrl: String = "",
    @Json(name = "published_at") val publishedAt: String = "",
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubReleaseAssetDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GitHubReleaseAssetDto(
    val name: String = "",
    @Json(name = "browser_download_url") val browserDownloadUrl: String = "",
    val size: Long = -1L,
    @Json(name = "content_type") val contentType: String? = null,
    val digest: String? = null
)

@JsonClass(generateAdapter = true)
data class ReleaseManifestDto(
    val applicationId: String? = null,
    val versionName: String? = null,
    val versionCode: Int? = null,
    val apkAssetName: String? = null,
    val sha256: String? = null,
    val fileSizeBytes: Long? = null,
    val minSdk: Int? = null,
    val releaseNotes: String? = null
)

data class ValidatedReleaseUpdate(
    val repoSlug: String,
    val tagName: String,
    val releaseTitle: String,
    val versionName: String,
    val versionCode: Int,
    val apkAssetName: String,
    val apkDownloadUrl: String,
    val expectedSizeBytes: Long,
    val sha256: String,
    val releaseNotes: String,
    val releasePageUrl: String,
    val publishedAt: String
)

sealed interface ReleaseEvaluationResult {
    data class UpdateAvailable(val release: ValidatedReleaseUpdate) : ReleaseEvaluationResult
    data class UpToDate(val latestVersionCode: Int, val latestVersionName: String) : ReleaseEvaluationResult
    data object NoPublishedRelease : ReleaseEvaluationResult
    data class MissingApkAsset(val expectedAssetName: String) : ReleaseEvaluationResult
    data class InvalidMetadata(val reason: String) : ReleaseEvaluationResult
    data class Failure(val error: UpdateCheckFailure) : ReleaseEvaluationResult
}

sealed interface UpdateCheckFailure {
    data object NetworkOffline : UpdateCheckFailure
    data object Timeout : UpdateCheckFailure
    data class RateLimited(val retryAfterSeconds: Long?) : UpdateCheckFailure
    data class HttpError(val code: Int) : UpdateCheckFailure
    data class Unexpected(val message: String) : UpdateCheckFailure
}

object ReleaseMetadataParser {
    const val METADATA_ASSET_NAME = "release-metadata.json"

    private val SHA256_REGEX = Regex("^[0-9a-f]{64}$")
    private val MARKER_BLOCK_REGEX = Regex(
        "<!--\\s*NETVIVA_RELEASE_METADATA\\s*([\\s\\S]*?)\\s*-->",
        setOf(RegexOption.IGNORE_CASE)
    )
    private val FENCED_JSON_REGEX = Regex(
        "```(?:json)?\\s*(\\{[\\s\\S]*?\\})\\s*```",
        setOf(RegexOption.IGNORE_CASE)
    )

    private val moshi: Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val manifestAdapter = moshi.adapter(ReleaseManifestDto::class.java)

    fun normalizeSha256(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim()
            .removePrefix("sha256:")
            .removePrefix("SHA256:")
            .trim()
            .lowercase()
        return if (SHA256_REGEX.matches(cleaned)) cleaned else null
    }

    fun isSafeApkAssetName(name: String?): Boolean {
        if (name.isNullOrBlank()) return false
        val trimmed = name.trim()
        if (!trimmed.endsWith(".apk", ignoreCase = true)) return false
        if (trimmed.contains("/") || trimmed.contains("\\") || trimmed.contains("..")) return false
        return trimmed.length <= 160
    }

    fun parseManifestJson(jsonText: String): ReleaseManifestDto? {
        return runCatching { manifestAdapter.fromJson(jsonText.trim()) }.getOrNull()
    }

    fun extractMetadataFromReleaseBody(body: String): ReleaseManifestDto? {
        if (body.isBlank()) return null

        val markerJson = MARKER_BLOCK_REGEX.find(body)?.groupValues?.getOrNull(1)?.trim()
        if (!markerJson.isNullOrBlank()) {
            parseManifestJson(markerJson)?.let { return it }
        }

        val matches = FENCED_JSON_REGEX.findAll(body)
        for (match in matches) {
            val candidate = match.groupValues.getOrNull(1)?.trim() ?: continue
            if (candidate.contains("versionCode") && candidate.contains("sha256")) {
                parseManifestJson(candidate)?.let { return it }
            }
        }
        return null
    }

    fun stripMetadataBlockForDisplay(body: String): String {
        val withoutMarker = MARKER_BLOCK_REGEX.replace(body, "")
        val withoutMetadataFence = FENCED_JSON_REGEX.replace(withoutMarker) { match ->
            val block = match.groupValues.getOrNull(1).orEmpty()
            if (block.contains("versionCode") && block.contains("sha256")) "" else match.value
        }
        return withoutMetadataFence.trim()
    }

    fun evaluateRelease(
        config: GitHubRepositoryConfig,
        releaseDto: GitHubLatestReleaseDto,
        externalManifestJson: String?,
        allowLocalhostUrlsForTests: Boolean = false
    ): ReleaseEvaluationResult {
        if (releaseDto.draft || releaseDto.prerelease || releaseDto.tagName.isBlank()) {
            return ReleaseEvaluationResult.NoPublishedRelease
        }

        val manifest = when {
            !externalManifestJson.isNullOrBlank() -> parseManifestJson(externalManifestJson)
            else -> extractMetadataFromReleaseBody(releaseDto.body)
        } ?: return ReleaseEvaluationResult.InvalidMetadata(
            "Release metadata is missing or invalid."
        )

        val versionName = manifest.versionName?.trim().orEmpty()
        val versionCode = manifest.versionCode ?: -1
        val apkAssetName = manifest.apkAssetName?.trim().orEmpty()
        val normalizedSha = normalizeSha256(manifest.sha256)

        if (versionName.isBlank()) {
            return ReleaseEvaluationResult.InvalidMetadata("Release metadata is missing versionName.")
        }
        if (versionCode <= 0) {
            return ReleaseEvaluationResult.InvalidMetadata("Release metadata has invalid versionCode.")
        }
        if (!isSafeApkAssetName(apkAssetName)) {
            return ReleaseEvaluationResult.InvalidMetadata("Release metadata has missing or unsafe apkAssetName.")
        }
        if (normalizedSha == null) {
            return ReleaseEvaluationResult.InvalidMetadata("Release metadata has missing or malformed sha256 digest.")
        }

        val declaredAppId = manifest.applicationId?.trim()
        if (!declaredAppId.isNullOrBlank() && declaredAppId != config.expectedApplicationId) {
            return ReleaseEvaluationResult.InvalidMetadata(
                "Release applicationId ($declaredAppId) does not match installed app (${config.expectedApplicationId})."
            )
        }

        // Strict integer versionCode comparison: never allow equal version or downgrade.
        if (versionCode <= config.currentVersionCode) {
            return ReleaseEvaluationResult.UpToDate(
                latestVersionCode = versionCode,
                latestVersionName = versionName
            )
        }

        val matchingAsset = releaseDto.assets.firstOrNull { it.name.trim() == apkAssetName }
            ?: return ReleaseEvaluationResult.MissingApkAsset(apkAssetName)

        val safeDownloadUrl = GitHubRepositoryConfig.validateTrustedHttpsUrl(
            url = matchingAsset.browserDownloadUrl,
            allowCustomLocalhostForTests = allowLocalhostUrlsForTests,
            isApiEndpoint = false
        )?.toString()
            ?: return ReleaseEvaluationResult.InvalidMetadata(
                "APK asset download URL must use HTTPS on a trusted GitHub host."
            )

        // If GitHub REST API provides an asset digest, ensure consistency with release metadata.
        val apiAssetSha = normalizeSha256(matchingAsset.digest)
        if (matchingAsset.digest != null && apiAssetSha != null && apiAssetSha != normalizedSha) {
            return ReleaseEvaluationResult.InvalidMetadata(
                "Release metadata sha256 does not match GitHub asset digest."
            )
        }

        val metadataSize = manifest.fileSizeBytes ?: -1L
        val assetSize = matchingAsset.size
        if (metadataSize > 0L && assetSize > 0L && metadataSize != assetSize) {
            return ReleaseEvaluationResult.InvalidMetadata(
                "Release metadata fileSizeBytes does not match GitHub asset size."
            )
        }

        val expectedSize = when {
            assetSize > 0L -> assetSize
            metadataSize > 0L -> metadataSize
            else -> -1L
        }

        val cleanNotes = manifest.releaseNotes?.trim()?.takeIf { it.isNotBlank() }
            ?: stripMetadataBlockForDisplay(releaseDto.body)

        val safeReleasePageUrl = GitHubRepositoryConfig.validateTrustedHttpsUrl(
            url = releaseDto.htmlUrl,
            allowCustomLocalhostForTests = allowLocalhostUrlsForTests,
            isApiEndpoint = false
        )?.toString() ?: config.latestReleasePageUrl()

        return ReleaseEvaluationResult.UpdateAvailable(
            ValidatedReleaseUpdate(
                repoSlug = config.slug,
                tagName = releaseDto.tagName.trim(),
                releaseTitle = releaseDto.name.ifBlank { releaseDto.tagName }.trim(),
                versionName = versionName,
                versionCode = versionCode,
                apkAssetName = apkAssetName,
                apkDownloadUrl = safeDownloadUrl,
                expectedSizeBytes = expectedSize,
                sha256 = normalizedSha,
                releaseNotes = cleanNotes,
                releasePageUrl = safeReleasePageUrl,
                publishedAt = releaseDto.publishedAt.trim()
            )
        )
    }
}
