package com.glinet.configurator.data.datasource.remote.bluemerle

import com.glinet.configurator.domain.exception.SshException
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import okhttp3.Request
import timber.log.Timber
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Handles BlueMerle installation from GitHub releases.
 *
 * BlueMerle is a tool for managing GL-iNet router modem IMEI randomization.
 * GitHub: https://github.com/srlabs/blue-merle
 */
@Singleton
class BlueMerleInstaller @Inject constructor(
    private val httpClient: OkHttpClient,
    private val gson: Gson
) {
    companion object {
        private const val TAG = "BlueMerleInstaller"
        private const val GITHUB_API_BASE = "https://api.github.com/repos/srlabs/blue-merle"
        private const val GITHUB_RELEASES_LATEST = "$GITHUB_API_BASE/releases/latest"
        private const val GITHUB_RELEASES_TAG = "$GITHUB_API_BASE/releases/tags"
        private const val IPK_EXTENSION = ".ipk"
        private const val REQUEST_TIMEOUT_SECONDS = 30L
    }

    /**
     * Source for BlueMerle installation
     */
    enum class InstallSource {
        OPKG,              // Install from opkg repository
        GITHUB_LATEST,     // Install latest release from GitHub
        GITHUB_SPECIFIC    // Install specific version from GitHub
    }

    /**
     * Result of fetching BlueMerle release info
     */
    data class ReleaseInfo(
        val version: String,
        val downloadUrl: String,
        val fileName: String,
        val fileSize: Long,
        val publishedAt: String
    )

    /**
     * GitHub Release API response model
     */
    private data class GitHubRelease(
        @SerializedName("tag_name") val tagName: String,
        @SerializedName("name") val name: String,
        @SerializedName("published_at") val publishedAt: String,
        @SerializedName("assets") val assets: List<GitHubAsset>
    )

    /**
     * GitHub Asset model
     */
    private data class GitHubAsset(
        @SerializedName("name") val name: String,
        @SerializedName("browser_download_url") val browserDownloadUrl: String,
        @SerializedName("size") val size: Long
    )

    /**
     * Fetches the latest BlueMerle release information from GitHub.
     *
     * @return ReleaseInfo containing download URL and version info
     * @throws SshException if fetching fails or no .ipk file found
     */
    @Throws(SshException::class)
    suspend fun fetchLatestRelease(): ReleaseInfo {
        Timber.tag(TAG).d("Fetching latest BlueMerle release from GitHub")

        try {
            val request = Request.Builder()
                .url(GITHUB_RELEASES_LATEST)
                .addHeader("Accept", "application/vnd.github.v3+json")
                .build()

            val response = httpClient.newCall(request).execute()

            if (!response.isSuccessful) {
                val errorBody = response.body?.string() ?: "Unknown error"
                Timber.tag(TAG).e("GitHub API error: ${response.code} - $errorBody")

                // Handle rate limiting
                if (response.code == 403 && errorBody.contains("rate limit", ignoreCase = true)) {
                    throw SshException("GitHub API rate limit exceeded. Please try again later.")
                }

                throw SshException("Failed to fetch release info: HTTP ${response.code}")
            }

            val responseBody = response.body?.string()
                ?: throw SshException("Empty response from GitHub API")

            val release = gson.fromJson(responseBody, GitHubRelease::class.java)
                ?: throw SshException("Failed to parse GitHub release response")

            // Find the .ipk file in assets
            val ipkAsset = release.assets.firstOrNull { it.name.endsWith(IPK_EXTENSION) }
                ?: throw SshException("No .ipk file found in release ${release.tagName}")

            Timber.tag(TAG).d("Found BlueMerle ${release.tagName}: ${ipkAsset.name}")

            return ReleaseInfo(
                version = release.tagName.removePrefix("v"),
                downloadUrl = ipkAsset.browserDownloadUrl,
                fileName = ipkAsset.name,
                fileSize = ipkAsset.size,
                publishedAt = release.publishedAt
            )

        } catch (e: IOException) {
            Timber.tag(TAG).e(e, "Network error fetching BlueMerle release")
            throw SshException("Network error: ${e.message}. Check router internet connection.", e)
        } catch (e: SshException) {
            throw e
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error fetching BlueMerle release")
            throw SshException("Failed to fetch BlueMerle release: ${e.message}", e)
        }
    }

    /**
     * Fetches a specific BlueMerle release by version tag.
     *
     * @param version The version tag (e.g., "v1.0.0" or "1.0.0")
     * @return ReleaseInfo containing download URL and version info
     * @throws SshException if fetching fails or version not found
     */
    @Throws(SshException::class)
    suspend fun fetchSpecificRelease(version: String): ReleaseInfo {
        val tagName = if (version.startsWith("v")) version else "v$version"
        Timber.tag(TAG).d("Fetching BlueMerle release: $tagName")

        try {
            val request = Request.Builder()
                .url("$GITHUB_RELEASES_TAG/$tagName")
                .addHeader("Accept", "application/vnd.github.v3+json")
                .build()

            val response = httpClient.newCall(request).execute()

            if (!response.isSuccessful) {
                if (response.code == 404) {
                    throw SshException("BlueMerle version $tagName not found on GitHub")
                }

                val errorBody = response.body?.string() ?: "Unknown error"
                if (response.code == 403 && errorBody.contains("rate limit", ignoreCase = true)) {
                    throw SshException("GitHub API rate limit exceeded. Please try again later.")
                }

                throw SshException("Failed to fetch release info: HTTP ${response.code}")
            }

            val responseBody = response.body?.string()
                ?: throw SshException("Empty response from GitHub API")

            val release = gson.fromJson(responseBody, GitHubRelease::class.java)
                ?: throw SshException("Failed to parse GitHub release response")

            // Find the .ipk file in assets
            val ipkAsset = release.assets.firstOrNull { it.name.endsWith(IPK_EXTENSION) }
                ?: throw SshException("No .ipk file found in release $tagName")

            Timber.tag(TAG).d("Found BlueMerle ${release.tagName}: ${ipkAsset.name}")

            return ReleaseInfo(
                version = release.tagName.removePrefix("v"),
                downloadUrl = ipkAsset.browserDownloadUrl,
                fileName = ipkAsset.name,
                fileSize = ipkAsset.size,
                publishedAt = release.publishedAt
            )

        } catch (e: IOException) {
            Timber.tag(TAG).e(e, "Network error fetching BlueMerle release")
            throw SshException("Network error: ${e.message}. Check router internet connection.", e)
        } catch (e: SshException) {
            throw e
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error fetching BlueMerle release")
            throw SshException("Failed to fetch BlueMerle release: ${e.message}", e)
        }
    }

    /**
     * Fetches release info based on source and version settings.
     *
     * @param source The installation source
     * @param version The specific version (only used for GITHUB_SPECIFIC)
     * @return ReleaseInfo if source is GitHub, null if source is OPKG
     * @throws SshException if fetching from GitHub fails
     */
    @Throws(SshException::class)
    suspend fun fetchReleaseInfo(source: InstallSource, version: String? = null): ReleaseInfo? {
        return when (source) {
            InstallSource.OPKG -> null
            InstallSource.GITHUB_LATEST -> fetchLatestRelease()
            InstallSource.GITHUB_SPECIFIC -> {
                if (version.isNullOrBlank()) {
                    throw SshException("Version must be specified for GITHUB_SPECIFIC source")
                }
                fetchSpecificRelease(version)
            }
        }
    }

    /**
     * Validates a version string format.
     *
     * @param version The version string to validate
     * @return true if valid format (e.g., "1.0.0", "v1.0.0")
     */
    fun isValidVersionFormat(version: String): Boolean {
        val cleanVersion = version.removePrefix("v")
        return cleanVersion.matches(Regex("^\\d+\\.\\d+\\.\\d+(-[a-zA-Z0-9.]+)?$"))
    }

    /**
     * Generates wget command for downloading BlueMerle from GitHub.
     *
     * @param releaseInfo The release information containing download URL
     * @param remotePath The path on router where to save the file (default: /tmp/blue-merle.ipk)
     * @return The wget command string
     */
    fun generateWgetCommand(releaseInfo: ReleaseInfo, remotePath: String = "/tmp/blue-merle.ipk"): String {
        return "wget -O $remotePath '${releaseInfo.downloadUrl}'"
    }

    /**
     * Generates opkg install command for the downloaded .ipk file.
     *
     * @param ipkPath Path to the .ipk file on router
     * @return The opkg install command string
     */
    fun generateInstallCommand(ipkPath: String = "/tmp/blue-merle.ipk"): String {
        return "opkg install $ipkPath"
    }

    /**
     * Generates cleanup command to remove the downloaded .ipk file.
     *
     * @param ipkPath Path to the .ipk file on router
     * @return The rm command string
     */
    fun generateCleanupCommand(ipkPath: String = "/tmp/blue-merle.ipk"): String {
        return "rm -f $ipkPath"
    }
}
