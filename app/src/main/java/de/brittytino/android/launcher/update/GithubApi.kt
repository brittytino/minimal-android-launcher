package de.brittytino.android.launcher.update

import retrofit2.http.GET
import retrofit2.http.Path

/**
 * Retrofit interface for the GitHub Releases REST API.
 */
interface GithubApi {
    @GET("repos/{owner}/{repo}/releases/latest")
    suspend fun getLatestRelease(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): GithubRelease
}
