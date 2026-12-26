package de.brittytino.android.launcher.actions.lock

import android.accessibilityservice.AccessibilityService
import de.brittytino.android.launcher.ui.components.showFoxDialog
import de.brittytino.android.launcher.ui.components.HtmlText
import de.brittytino.android.launcher.ui.components.FoxDialog
import de.brittytino.android.launcher.ui.components.FoxCard
import de.brittytino.android.launcher.ui.components.CheckRow
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import de.brittytino.android.launcher.Application
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.mindful.TimeUpActivity

class LauncherAccessibilityService : AccessibilityService() {
    private lateinit var repo: de.brittytino.android.launcher.data.FocusModeRepository

    override fun onCreate() {
        super.onCreate()
        repo = controller.repository
        instance = this
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    private val controller get() = (application as Application).focusController

    /**
     * Keyboards and call screens open windows on top of other apps. They are never a distraction,
     * and blocking them would make it impossible to type the unlock phrase or to take a call.
     */
    private fun isEssential(packageName: String): Boolean {
        val keyboard = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
            ?.substringBefore('/')
        return packageName == keyboard || packageName in CALL_PACKAGES
    }

    override fun onInterrupt() {}

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val packageName = event.packageName?.toString() ?: return
            
            if (packageName != SYSTEM_UI && !isEssential(packageName)) {
                foregroundPackage = packageName
            }

            // a timed session may have ended in the meantime
            controller.tick()

            // Quiet Mode: Collapse shade/recents if handled by SystemUI
            // This is a rough active defense against distractions
            if (repo.isQuietMode && SYSTEM_UI == packageName) {
                performGlobalAction(GLOBAL_ACTION_BACK)
                return
            }
            
            // Block if ACTIVE or UNLOCK_PENDING.
            // If PAUSED, we allow access (prompt: "allow temporary access... within the launcher UI")
            // We assume launches are from launcher or user is just checking something briefly.
            // Strict "origin" check is omitted to avoid blocking valid flows like permissions/recents.
            val shouldEnforce = repo.focusState == de.brittytino.android.launcher.data.FocusModeRepository.FocusState.ACTIVE ||
                                repo.focusState == de.brittytino.android.launcher.data.FocusModeRepository.FocusState.UNLOCK_PENDING

            if (shouldEnforce && !repo.isAppAllowed(packageName) && !isEssential(packageName)) {
                // Focus Mode Violation!
                val intent = Intent(this, de.brittytino.android.launcher.ui.focus.FocusModeOverlayActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION
                startActivity(intent)
            }
        }
    }

    companion object {
        private const val TAG = "Launcher Accessibility"
        private const val ACTION_REQUEST_ENABLE = "ACTION_REQUEST_ENABLE"
        const val ACTION_LOCK_SCREEN = "ACTION_LOCK_SCREEN"
        const val ACTION_RECENT_APPS = "ACTION_RECENT_APPS"
        private const val SYSTEM_UI = "com.android.systemui"
        private val CALL_PACKAGES = setOf(
            "com.android.phone",
            "com.android.server.telecom",
            "com.android.incallui",
            "com.google.android.incallui",
            "com.samsung.android.incallui"
        )

        private var instance: LauncherAccessibilityService? = null
        private var foregroundPackage: String? = null

        /** Interrupts the visit of [packageName], unless the user has already left the app. */
        fun onVisitTimeUp(packageName: String, minutes: Int) {
            if (foregroundPackage != packageName) return
            instance?.let { it.startActivity(TimeUpActivity.createIntent(it, packageName, minutes)) }
        }

        private fun invoke(context: Context, action: String, failureMessageRes: Int) {
            try {
                context.startService(
                    Intent(
                        context,
                        LauncherAccessibilityService::class.java
                    ).apply {
                        this.action = action
                    })
            } catch (_: Exception) {
                Toast.makeText(
                    context,
                    context.getString(failureMessageRes),
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        fun lockScreen(context: Context) {
            if (!isEnabled(context)) {
                showEnableDialog(context)
            } else {
                invoke(context, ACTION_LOCK_SCREEN, R.string.alert_lock_screen_failed)
            }
        }

        fun openRecentApps(context: Context) {
            if (!isEnabled(context)) {
                showEnableDialog(context)
            } else {
                invoke(context, ACTION_RECENT_APPS, R.string.alert_recent_apps_failed)
            }
        }

        fun isEnabled(context: Context): Boolean {
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false

            return enabledServices.split(":")
                .contains("${context.packageName}/${LauncherAccessibilityService::class.java.name}")
                .also { Log.d(TAG, "Accessibility Service enabled: $it") }
        }

        fun showEnableDialog(context: Context) {
            showFoxDialog(context) { close -> ConsentDialog(context, close) }
        }

        /** The permission is powerful, so nobody should grant it by accident. */
        @Composable
        private fun ConsentDialog(context: Context, close: () -> Unit) {
            val consents = listOf(
                R.string.dialog_consent_accessibility_privileges,
                R.string.dialog_consent_accessibility_other_options,
                R.string.dialog_consent_accessibility_consent,
                R.string.dialog_consent_accessibility_data_collection
            )
            var checked by remember { mutableStateOf(emptySet<Int>()) }
            FoxDialog(
                stringResource(R.string.dialog_consent_accessibility_title), close, pose = R.drawable.mascot_worried,
                confirm = stringResource(R.string.dialog_consent_accessibility_ok),
                confirmEnabled = checked.size == consents.size,
                onConfirm = {
                    close()
                    invoke(context, ACTION_REQUEST_ENABLE, R.string.alert_enable_accessibility_failed)
                }
            ) {
                HtmlText(stringResource(R.string.dialog_consent_accessibility_text))
                FoxCard {
                    consents.forEach { text ->
                        CheckRow(stringResource(text), text in checked) {
                            checked = if (it) checked + text else checked - text
                        }
                    }
                }
            }
        }
    }


    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        intent?.action?.let { action ->
            if (!isEnabled(this)) {
                Toast.makeText(
                    this,
                    getString(R.string.toast_accessibility_service_not_enabled),
                    Toast.LENGTH_LONG
                ).show()
                requestEnable()
                return START_NOT_STICKY
            }

            when (action) {
                ACTION_REQUEST_ENABLE -> {} // do nothing
                ACTION_LOCK_SCREEN -> handleLockScreen()
                ACTION_RECENT_APPS -> performGlobalAction(GLOBAL_ACTION_RECENTS)
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun requestEnable() {
        startActivity(
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
            )
        )
    }

    private fun handleLockScreen() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            Toast.makeText(
                this,
                getText(R.string.toast_lock_screen_not_supported),
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val success = performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        if (!success) {
            Toast.makeText(
                this,
                getText(R.string.alert_lock_screen_failed),
                Toast.LENGTH_LONG
            ).show()
            requestEnable()
        }
    }
}