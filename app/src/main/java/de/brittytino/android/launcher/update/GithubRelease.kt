package de.brittytino.android.launcher.update

import com.google.gson.annotations.SerializedName

/**
 * Represents a GitHub release from the GitHub REST API.
 */
data class GithubRelease(
    @SerializedName("tag_name") val tagName: String,
    @SerializedName("html_url") val htmlUrl: String,
    @SerializedName("name") val name: String?,
    @SerializedName("body") val body: String?,
    @SerializedName("prerelease") val preRelease: Boolean = false,
    @SerializedName("draft") val draft: Boolean = false
)
