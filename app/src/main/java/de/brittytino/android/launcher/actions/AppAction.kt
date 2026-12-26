package de.brittytino.android.launcher.actions

import android.app.Service
import de.brittytino.android.launcher.ui.components.showFoxDialog
import de.brittytino.android.launcher.ui.components.FoxDialog
import androidx.compose.ui.res.stringResource
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.util.Log
import android.widget.Toast
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.apps.AppInfo
import de.brittytino.android.launcher.apps.AbstractAppInfo.Companion.INVALID_USER
import de.brittytino.android.launcher.apps.DetailedAppInfo
import de.brittytino.android.launcher.mindful.LaunchGuard
import de.brittytino.android.launcher.ui.list.apps.openSettings
import de.brittytino.android.launcher.ui.settings.delay.AppLaunchDelayOverlayActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@SerialName("action:app")
class AppAction(val app: AppInfo) : Action {

    override fun invoke(context: Context, rect: Rect?): Boolean {
        if (app.packageName == context.packageName) {
            return launchOrPrompt(context, rect)
        }

        CoroutineScope(Dispatchers.Main).launch {
            val delay = LaunchGuard.requiredDelay(context, app.packageName)
            if (delay <= 0 || !showDelayOverlay(context, rect, delay)) {
                launchOrPrompt(context, rect)
            }
        }
        return true
    }

    private fun showDelayOverlay(context: Context, rect: Rect?, delaySeconds: Int): Boolean {
        val activityInfo = app.getLauncherActivityInfo(context)
        val intent = Intent(context, AppLaunchDelayOverlayActivity::class.java).apply {
            putExtra("EXTRA_PACKAGE_NAME", app.packageName)
            putExtra("EXTRA_DELAY_SECONDS", delaySeconds)
            putExtra("EXTRA_SOURCE_RECT", rect)
            if (activityInfo != null) {
                putExtra("EXTRA_USER_HANDLE", activityInfo.user)
                putExtra("EXTRA_COMPONENT_NAME", activityInfo.componentName)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w("Launcher", "Unable to show launch delay", e)
            false
        }
    }

    private fun launchOrPrompt(context: Context, rect: Rect?): Boolean {
        if (performLaunch(context, rect)) {
            LaunchGuard.onAppOpened(context, app.packageName)
            return true
        }
        return showLaunchFailureDialog(context)
    }

    private fun performLaunch(context: Context, rect: Rect?): Boolean {
        val packageName = app.packageName
        if (app.user != INVALID_USER) {
            val launcherApps =
                context.getSystemService(Service.LAUNCHER_APPS_SERVICE) as LauncherApps
            app.getLauncherActivityInfo(context)?.let { app ->
                Log.i("Launcher", "Starting ${this.app}")
                try {
                    launcherApps.startMainActivity(app.componentName, app.user, rect, null)
                } catch (e: SecurityException) {
                    Log.i("Launcher", "Unable to start ${this.app}: ${e.message}")
                    Toast.makeText(context, context.getString(R.string.toast_cant_launch_app), Toast.LENGTH_LONG).show()
                    return false
                }
                return true
            }
        }

        context.packageManager.getLaunchIntentForPackage(packageName)?.let {
            it.addCategory(Intent.CATEGORY_LAUNCHER)
            try {
                context.startActivity(it)
            } catch (_: ActivityNotFoundException) {
                return false
            }
            return true
        }
        return false
    }

    private fun showLaunchFailureDialog(context: Context): Boolean {
        /* check if app is installed */
        if (isAvailable(context)) {
            showFoxDialog(context) { close ->
                FoxDialog(
                    stringResource(R.string.alert_cant_open_title), close, stringResource(R.string.alert_cant_open_message),
                    pose = R.drawable.mascot_worried,
                    onConfirm = {
                        close()
                        app.openSettings(context)
                    }
                )
            }
            return true
        }
        return false
    }

    override fun label(context: Context): String {
        return DetailedAppInfo.fromAppInfo(app, context)?.getCustomLabel(context).toString()
    }

    override fun getIcon(context: Context): Drawable? {
        return DetailedAppInfo.fromAppInfo(app, context)?.getIcon(context)
    }

    override fun isAvailable(context: Context): Boolean {
        // check if app is installed
        return DetailedAppInfo.fromAppInfo(app, context) != null
    }

    override fun canReachSettings(): Boolean {
        return false
    }
}