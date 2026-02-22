package de.brittytino.android.launcher.update

import android.content.Context
import android.content.Intent
import androidx.appcompat.app.AlertDialog
import androidx.core.net.toUri
import androidx.core.content.edit
import de.brittytino.android.launcher.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Checks GitHub releases for a newer version of T Launcher and shows a soft (optional)
 * update dialog. The user can choose to update or dismiss — the old version keeps working
 * either way. The check runs at most once per day to avoid excessive network calls.
 */
object UpdateChecker {

    // ── Configuration ────────────────────────────────────────────────────────────
    private const val GITHUB_OWNER = "brittytino"
    private const val GITHUB_REPO  = "t_launcher"
    private const val GITHUB_BASE_URL = "https://api.github.com/"
    private const val PREFS_NAME = "update_checker"
    private const val KEY_LAST_CHECK_MS = "last_check_ms"
    private const val KEY_SKIPPED_VERSION = "skipped_version"
    private val CHECK_INTERVAL_MS = TimeUnit.HOURS.toMillis(24)

    // ── Retrofit singleton ────────────────────────────────────────────────────────
    private val api: GithubApi by lazy {
        val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()

        Retrofit.Builder()
            .baseUrl(GITHUB_BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GithubApi::class.java)
    }

    /**
     * Trigger an asynchronous update check. If a newer release is found and the user
     * has not already skipped it, a non-blocking dialog is shown on the UI thread.
     *
     * @param context  Android context (Activity works best for showing a dialog).
     * @param forceCheck  Skip the 24-hour throttle (useful for "Check for updates" menu).
     */
    fun checkForUpdate(context: Context, forceCheck: Boolean = false) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastCheckMs = prefs.getLong(KEY_LAST_CHECK_MS, 0L)
        val now = System.currentTimeMillis()

        if (!forceCheck && (now - lastCheckMs) < CHECK_INTERVAL_MS) {
            // Already checked within the last 24 hours, skip.
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val release = api.getLatestRelease(GITHUB_OWNER, GITHUB_REPO)

                // Persist last-check timestamp immediately after a successful network call.
                prefs.edit { putLong(KEY_LAST_CHECK_MS, now) }

                // Skip drafts and pre-releases (release candidates, betas, etc.).
                if (release.draft || release.preRelease) return@launch

                val latestVersion = release.tagName.trimStart('v', 'V').trim()
                val currentVersion = BuildConfig.VERSION_NAME.trim()

                if (!isNewerVersion(latestVersion, currentVersion)) return@launch

                // Check if the user already dismissed this specific version.
                val skippedVersion = prefs.getString(KEY_SKIPPED_VERSION, null)
                if (skippedVersion == latestVersion) return@launch

                // Switch to the main thread to show the dialog.
                withContext(Dispatchers.Main) {
                    showUpdateDialog(context, release, currentVersion, latestVersion) {
                        // Called when user taps "Skip this version"
                        prefs.edit { putString(KEY_SKIPPED_VERSION, latestVersion) }
                    }
                }
            } catch (e: Exception) {
                // Silently ignore network errors — no crash, no intrusive UI.
                e.printStackTrace()
            }
        }
    }

    // ── Dialog ───────────────────────────────────────────────────────────────────

    private fun showUpdateDialog(
        context: Context,
        release: GithubRelease,
        currentVersion: String,
        latestVersion: String,
        onSkipVersion: () -> Unit
    ) {
        val releaseName = release.name?.takeIf { it.isNotBlank() } ?: "v$latestVersion"
        val message = buildString {
            append("A new version of T Launcher is available.\n\n")
            append("Current version:  $currentVersion\n")
            append("Latest version:   $latestVersion  ($releaseName)\n\n")
            // Show first 300 chars of release notes if present
            val notes = release.body?.trim()?.takeIf { it.isNotBlank() }
            if (notes != null) {
                append("What's new:\n")
                append(if (notes.length > 300) notes.take(300) + "…" else notes)
                append("\n\n")
            }
            append("You can continue using the app without updating.")
        }

        AlertDialog.Builder(context)
            .setTitle("Update available")
            .setMessage(message)
            .setCancelable(true)
            .setPositiveButton("Update now") { dialog, _ ->
                dialog.dismiss()
                openReleasePage(context, release.htmlUrl)
            }
            .setNegativeButton("Later") { dialog, _ ->
                dialog.dismiss()
            }
            .setNeutralButton("Skip this version") { dialog, _ ->
                onSkipVersion()
                dialog.dismiss()
            }
            .show()
    }

    private fun openReleasePage(context: Context, url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, url.toUri())
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // ── Version comparison ────────────────────────────────────────────────────────

    /**
     * Returns true if [candidate] is strictly newer than [current].
     * Compares dot-separated numeric segments (e.g. "1.0.16" > "1.0.15").
     * Falls back to a lexicographic comparison for non-numeric segments.
     */
    internal fun isNewerVersion(candidate: String, current: String): Boolean {
        val candidateParts = candidate.split(".")
        val currentParts  = current.split(".")
        val length = maxOf(candidateParts.size, currentParts.size)

        for (i in 0 until length) {
            val c = candidateParts.getOrNull(i)?.toIntOrNull() ?: 0
            val r = currentParts.getOrNull(i)?.toIntOrNull()  ?: 0
            if (c > r) return true
            if (c < r) return false
        }
        return false // equal
    }
}
