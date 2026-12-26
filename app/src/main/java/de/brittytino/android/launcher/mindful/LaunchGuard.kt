package de.brittytino.android.launcher.mindful

import android.content.Context
import android.telecom.TelecomManager
import android.util.Log
import de.brittytino.android.launcher.Application
import de.brittytino.android.launcher.data.AppDatabase
import de.brittytino.android.launcher.preferences.LauncherPreferences

/**
 * Decides how much friction stands between the user and an app.
 */
object LaunchGuard {
    private const val EXTRA_SECONDS_PER_OPEN = 2
    private const val MAX_EXTRA_SECONDS = 30

    /** @return seconds to wait before [packageName] may be opened, 0 if it opens right away */
    suspend fun requiredDelay(context: Context, packageName: String): Int {
        return try {
            val delay = AppDatabase.getDatabase(context).appLaunchDelayDao()
                .getDelayForApp(packageName)
                ?.takeIf { it.enabled && it.delaySeconds > 0 }
                ?.delaySeconds
                ?: return 0
            if (isDefaultDialer(context, packageName)) return 0

            if (LauncherPreferences.mindful().escalatingDelay()) {
                escalate(delay, progress(context).opensToday(packageName))
            } else {
                delay
            }
        } catch (e: Exception) {
            // a broken database must not make the phone unusable
            Log.e("LaunchGuard", "Unable to look up launch delay", e)
            0
        }
    }

    /** Every visit makes the next one a little slower. */
    internal fun escalate(baseSeconds: Int, opensToday: Int): Int =
        baseSeconds + (opensToday * EXTRA_SECONDS_PER_OPEN).coerceIn(0, MAX_EXTRA_SECONDS)

    fun onAppOpened(context: Context, packageName: String) =
        progress(context).recordOpen(packageName)

    fun onAppResisted(context: Context, packageName: String) =
        progress(context).recordResisted(packageName)

    private fun progress(context: Context) =
        (context.applicationContext as Application).progressRepository

    private fun isDefaultDialer(context: Context, packageName: String): Boolean =
        (context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager)
            ?.defaultDialerPackage == packageName
}
