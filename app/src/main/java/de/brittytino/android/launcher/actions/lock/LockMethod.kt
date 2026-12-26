package de.brittytino.android.launcher.actions.lock

import android.content.Context
import de.brittytino.android.launcher.ui.components.showFoxDialog
import de.brittytino.android.launcher.ui.components.RowDivider
import de.brittytino.android.launcher.ui.components.LinkRow
import de.brittytino.android.launcher.ui.components.FoxDialog
import de.brittytino.android.launcher.ui.components.FoxCard
import androidx.compose.ui.res.stringResource
import android.os.Build
import de.brittytino.android.launcher.BuildConfig
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.preferences.LauncherPreferences


enum class LockMethod(
    private val lock: (Context) -> Unit,
    private val isEnabled: (Context) -> Boolean,
    private val enable: (Context) -> Unit
) {
    DEVICE_ADMIN(
        LauncherDeviceAdmin::lockScreen,
        LauncherDeviceAdmin::isDeviceAdmin,
        LauncherDeviceAdmin::lockScreen
    ),
    ACCESSIBILITY_SERVICE(
        LauncherAccessibilityService::lockScreen,
        LauncherAccessibilityService::isEnabled,
        LauncherAccessibilityService::showEnableDialog
    ),
    ;

    fun lockOrEnable(context: Context) {
        if (!this.isEnabled(context)) {
            chooseMethod(context)
            return
        }
        this.lock(context)
    }

    companion object {
        fun chooseMethod(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P ||
                ! BuildConfig.USE_ACCESSIBILITY_SERVICE) {
                // only device admin is available
                setMethod(context, DEVICE_ADMIN)
                return
            }
            showFoxDialog(context) { close ->
                FoxDialog(
                    stringResource(R.string.screen_lock_method_dialog_title), close,
                    stringResource(R.string.lock_method_text), confirm = null
                ) {
                    FoxCard {
                        LinkRow(
                            stringResource(R.string.screen_lock_method_use_device_admin),
                            stringResource(R.string.lock_method_admin_text)
                        ) {
                            close()
                            setMethod(context, DEVICE_ADMIN)
                        }
                        RowDivider()
                        LinkRow(
                            stringResource(R.string.screen_lock_method_use_accessibility),
                            stringResource(R.string.lock_method_accessibility_text)
                        ) {
                            close()
                            setMethod(context, ACCESSIBILITY_SERVICE)
                        }
                    }
                }
            }
        }

        private fun setMethod(context: Context, m: LockMethod) {
            LauncherPreferences.actions().lockMethod(m)
            if (!m.isEnabled(context))
                m.enable(context)
        }
    }
}