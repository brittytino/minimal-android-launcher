package de.brittytino.android.launcher.ui.list

import android.os.Build
import de.brittytino.android.launcher.ui.UIObjectActivity
import de.brittytino.android.launcher.ui.components.TopBarButton
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import android.os.Bundle
import android.window.OnBackInvokedDispatcher
import de.brittytino.android.launcher.Application
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.actions.LauncherAction
import de.brittytino.android.launcher.apps.AppFilter
import de.brittytino.android.launcher.apps.hidePrivateSpaceWhenLocked
import de.brittytino.android.launcher.apps.isPrivateSpaceLocked
import de.brittytino.android.launcher.apps.isPrivateSpaceSetUp
import de.brittytino.android.launcher.apps.togglePrivateSpaceLock
import de.brittytino.android.launcher.databinding.ActivityListBinding
import de.brittytino.android.launcher.preferences.LauncherPreferences

/**
 * The [AppListActivity] is used to view all apps and edit their settings.
 * The activity itself can also be chosen to be launched as an action.
 */
class AppListActivity : UIObjectActivity() {
    var favoritesVisibility = AppFilter.Companion.AppSetVisibility.VISIBLE
    var privateSpaceVisibility = AppFilter.Companion.AppSetVisibility.VISIBLE
    var hiddenVisibility = AppFilter.Companion.AppSetVisibility.HIDDEN

    private var lock by mutableStateOf<Boolean?>(null)

    private lateinit var binding: ActivityListBinding

    private fun updateLockIcon(locked: Boolean) {
        if (
            // hide lock when private space does not exist
            !isPrivateSpaceSetUp(this)
            // hide lock when private space apps are hidden from the main list and we are not in the private space list
            || (LauncherPreferences.apps().hidePrivateSpaceApps()
                    && privateSpaceVisibility != AppFilter.Companion.AppSetVisibility.EXCLUSIVE)
            // hide lock when private space is locked and the hidden when locked setting is set
            || (locked && hidePrivateSpaceWhenLocked(this))
        ) {
            lock = null
            return
        }
        lock = locked
    }

    /** @param key name of an extra which contains what to show */
    @Suppress("deprecation") // required to support API level < 33
    private fun visibility(key: String, default: AppFilter.Companion.AppSetVisibility) =
        intent.getSerializableExtra(key) as? AppFilter.Companion.AppSetVisibility ?: default

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        favoritesVisibility = visibility(KEY_FAVORITES_VISIBILITY, favoritesVisibility)
        privateSpaceVisibility = visibility(KEY_PRIVATE_SPACE_VISIBILITY, privateSpaceVisibility)
        hiddenVisibility = visibility(KEY_HIDDEN_VISIBILITY, hiddenVisibility)


        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_OVERLAY
            ) {
                finish()
            }
        }

        // Initialise layout
        binding = ActivityListBinding.inflate(layoutInflater)
        setContentView(binding.root)
        useSoftInputResizeWorkaround(binding.listContainer)

        binding.listHeader.onBack = { finish() }
        binding.listHeader.actions = {
            lock?.let { locked ->
                TopBarButton(
                    if (locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    stringResource(if (locked) R.string.tooltip_unlock_private_space else R.string.tooltip_lock_private_space)
                ) {
                    togglePrivateSpaceLock(this@AppListActivity)
                    if (privateSpaceVisibility == AppFilter.Companion.AppSetVisibility.EXCLUSIVE) finish()
                }
            }
            TopBarButton(Icons.Rounded.Settings, stringResource(R.string.settings)) {
                LauncherAction.SETTINGS.launch(this@AppListActivity)
            }
        }

        if (privateSpaceVisibility == AppFilter.Companion.AppSetVisibility.EXCLUSIVE) {
            isPrivateSpaceSetUp(this, showToast = true, launchSettings = true)
            if (isPrivateSpaceLocked(this)) {
                togglePrivateSpaceLock(this)
            }
        }

        updateLockIcon(isPrivateSpaceLocked(this))

        val privateSpaceLocked = (this.applicationContext as Application).privateSpaceLocked
        privateSpaceLocked.observe(this) { updateLockIcon(it) }
    }

    fun updateTitle() {
        val titleResource =
                if (hiddenVisibility == AppFilter.Companion.AppSetVisibility.EXCLUSIVE) {
                    R.string.list_title_hidden
                } else if (privateSpaceVisibility == AppFilter.Companion.AppSetVisibility.EXCLUSIVE) {
                    R.string.list_title_private_space
                } else if (favoritesVisibility == AppFilter.Companion.AppSetVisibility.EXCLUSIVE) {
                    R.string.list_title_favorite
                } else {
                    R.string.list_title_view
                }
        binding.listHeader.title = getString(titleResource)
    }

    override fun adjustLayout() {
        updateTitle()
    }

    override fun onPause() {
        super.onPause()
        // ensure that the activity closes then an app is launched
        // and when the user navigates to recent apps
        finish()
    }

    companion object {
        const val KEY_FAVORITES_VISIBILITY = "favoritesVisibility"
        const val KEY_PRIVATE_SPACE_VISIBILITY = "privateSpaceVisibility"
        const val KEY_HIDDEN_VISIBILITY = "hiddenVisibility"
        const val KEY_QUERY = "query"
    }
}
