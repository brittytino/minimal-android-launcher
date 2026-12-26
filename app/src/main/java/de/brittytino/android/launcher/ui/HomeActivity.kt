package de.brittytino.android.launcher.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.LifecycleResumeEffect
import de.brittytino.android.launcher.preferences.theme.ColorTheme
import de.brittytino.android.launcher.preferences.theme.FoxWallpaper
import de.brittytino.android.launcher.ui.home.FoxTalk
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.text.format.DateUtils
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.constraintlayout.widget.ConstraintSet
import androidx.core.graphics.drawable.toDrawable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import de.brittytino.android.launcher.Application
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.preferences.legacy.KEY_WALLPAPER_REPLACED
import de.brittytino.android.launcher.ui.components.FoxDialog
import de.brittytino.android.launcher.ui.components.QuietButton
import de.brittytino.android.launcher.ui.components.showFoxDialog
import de.brittytino.android.launcher.ui.settings.SettingsActivity
import de.brittytino.android.launcher.ui.settings.SettingsPage
import de.brittytino.android.launcher.ui.settings.openWallpaperPicker
import androidx.compose.ui.res.stringResource
import androidx.core.content.edit
import de.brittytino.android.launcher.actions.Action
import de.brittytino.android.launcher.actions.Gesture
import de.brittytino.android.launcher.actions.LauncherAction
import de.brittytino.android.launcher.actions.openAppsList
import de.brittytino.android.launcher.apps.AbstractDetailedAppInfo
import de.brittytino.android.launcher.apps.AppInfo
import de.brittytino.android.launcher.apps.PinnedShortcutInfo
import de.brittytino.android.launcher.data.FocusModeRepository
import de.brittytino.android.launcher.databinding.ActivityHomeBinding
import de.brittytino.android.launcher.game.PlayerState
import de.brittytino.android.launcher.mindful.FocusPlan
import de.brittytino.android.launcher.mindful.VisitTimer
import de.brittytino.android.launcher.openTutorial
import de.brittytino.android.launcher.preferences.LauncherPreferences
import de.brittytino.android.launcher.ui.focus.FocusModeActivity
import de.brittytino.android.launcher.ui.home.FocusAppsAdapter
import de.brittytino.android.launcher.ui.home.HomeScene
import de.brittytino.android.launcher.ui.home.HomeTarget
import de.brittytino.android.launcher.ui.home.HomeTargets
import de.brittytino.android.launcher.ui.home.freeRows
import de.brittytino.android.launcher.ui.settings.SceneTheme
import de.brittytino.android.launcher.ui.tutorial.TutorialActivity
import de.brittytino.android.launcher.ui.util.LauncherGestureActivity
import de.brittytino.android.launcher.update.UpdateChecker
import de.brittytino.android.launcher.widgets.WidgetPanel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * [HomeActivity] is the actual application Launcher,
 * what makes this application special / unique.
 *
 * In this activity we display the date and time,
 * and we listen for actions like tapping, swiping or button presses.
 *
 * As it also is the first thing that is started when someone opens Launcher,
 * it also contains some logic related to the overall application:
 * - Setting global variables (preferences etc.)
 * - Opening the [TutorialActivity] on new installations
 */
class HomeActivity : UIObject, LauncherGestureActivity() {

    private lateinit var binding: ActivityHomeBinding
    private lateinit var targets: HomeTargets

    private val focusController by lazy { (application as Application).focusController }

    private var sceneVisible by mutableStateOf(false)
    private var wallpaper by mutableStateOf(FoxWallpaper.PHONE)
    private var freeRows by mutableStateOf<IntRange?>(null)

    /** What the list of focus apps currently shows, to keep its scroll position when nothing changed. */
    private var displayedFocusApps: List<AbstractDetailedAppInfo>? = null

    private var sharedPreferencesListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, prefKey ->
            if (prefKey?.startsWith("clock.") == true ||
                prefKey?.startsWith("display.") == true
            ) {
                recreate()
            } else if (prefKey?.startsWith("action.") == true) {
                updateSettingsFallbackButtonVisibility()
            } else if (prefKey == LauncherPreferences.widgets().keys().widgets() ||
                prefKey?.startsWith("scene.") == true ||
                prefKey == "focus_state"
            ) {
                updateHome()
            }
        }

    private fun updateHome() {
        if (!this::binding.isInitialized) return
        val state = focusController.repository.focusState
        val focused = state != FocusModeRepository.FocusState.INACTIVE

        binding.homeWidgetContainer.visibility = if (focused) View.GONE else View.VISIBLE
        binding.focusClockLayout.visibility = if (focused) View.VISIBLE else View.GONE
        binding.focusAppsList.visibility = if (focused) View.VISIBLE else View.GONE
        // Other apps are available during a pause, but the focus session is still there.
        binding.pausedOverlay.visibility =
            if (state == FocusModeRepository.FocusState.PAUSED) View.VISIBLE else View.GONE

        sceneVisible = !focused && LauncherPreferences.scene().enabled()
        wallpaper = if (focused) FoxWallpaper.PHONE else LauncherPreferences.scene().wallpaper()

        if (focused) {
            showFocusHome()
        } else {
            showWidgets()
        }
    }

    private fun showWidgets() {
        displayedFocusApps = null
        applyWindowStyle(solidColor = null)
        binding.root.background = null
        val widgets = LauncherPreferences.widgets().widgets() ?: setOf()
        freeRows = freeRows(widgets.filter { it.panelId == WidgetPanel.HOME.id }.map { it.position })
        binding.homeWidgetContainer.updateWidgets(this, widgets)
    }

    /** Strict focus mode: plain background, no widgets, only the apps which were chosen. */
    private fun showFocusHome() {
        val isDark = isDarkMode()
        val textColor = getColor(if (isDark) R.color.focus_text_dark else R.color.focus_text_light)
        val background = getColor(if (isDark) R.color.focus_background_dark else R.color.focus_background_light)

        applyWindowStyle(solidColor = background)
        binding.root.setBackgroundColor(background)
        binding.focusClockTime.setTextColor(textColor)
        binding.focusClockDate.setTextColor(textColor)
        binding.focusSessionInfo.setTextColor(
            getColor(if (isDark) R.color.focus_accent_dark else R.color.focus_accent_light)
        )
        updateFocusLayout()
        updateSessionInfo()

        val allowed = (application as Application).apps.value.orEmpty()
            .filter { app ->
                when (val raw = app.getRawInfo()) {
                    is AppInfo -> raw.packageName
                    is PinnedShortcutInfo -> raw.packageName
                    else -> null
                }?.let { it != packageName && focusController.repository.isAppAllowed(it) } == true
            }
            .sortedBy { it.getLabel().lowercase() }
        if (allowed != displayedFocusApps) {
            displayedFocusApps = allowed
            binding.focusAppsList.adapter = FocusAppsAdapter(allowed, textColor)
        }
    }

    private fun updateSessionInfo() {
        val remaining = focusController.remainingMillis()
        binding.focusSessionInfo.text = when {
            focusController.repository.focusState == FocusModeRepository.FocusState.PAUSED ->
                getString(
                    R.string.home_focus_paused,
                    DateUtils.formatElapsedTime(focusController.pauseRemainingMillis() / 1000)
                )
            // Minutes are precise enough, a running countdown would be a distraction itself.
            remaining != null -> getMinutesText(R.plurals.home_focus_minutes_left, remaining + MINUTE_MS - 1)
            else -> getMinutesText(R.plurals.home_focus_minutes_done, focusController.focusedMillis())
        }
    }

    private fun getMinutesText(resource: Int, millis: Long): String {
        val minutes = (millis / MINUTE_MS).toInt()
        return resources.getQuantityString(resource, minutes, minutes)
    }

    /** Clock above the apps, or next to them if the screen is wide but not high. */
    private fun updateFocusLayout() {
        val configuration = resources.configuration
        val sideBySide = configuration.screenWidthDp >= 560 && configuration.screenHeightDp < 480
        ConstraintSet().apply {
            clone(binding.root)
            val parent = ConstraintSet.PARENT_ID
            val clock = R.id.focus_clock_layout
            val list = R.id.focus_apps_list
            val gap = resources.getDimensionPixelSize(R.dimen.focus_home_gap)
            if (sideBySide) {
                connect(clock, ConstraintSet.BOTTOM, parent, ConstraintSet.BOTTOM, 0)
                connect(clock, ConstraintSet.TOP, parent, ConstraintSet.TOP, 0)
                connect(clock, ConstraintSet.END, R.id.focus_guideline, ConstraintSet.START, 0)
                connect(list, ConstraintSet.TOP, parent, ConstraintSet.TOP, gap)
                connect(list, ConstraintSet.START, R.id.focus_guideline, ConstraintSet.END, 0)
                setVerticalBias(list, 0.5f)
            } else {
                clear(clock, ConstraintSet.BOTTOM)
                connect(clock, ConstraintSet.TOP, parent, ConstraintSet.TOP, 2 * gap)
                connect(clock, ConstraintSet.END, parent, ConstraintSet.END, 0)
                connect(list, ConstraintSet.TOP, clock, ConstraintSet.BOTTOM, gap)
                connect(list, ConstraintSet.START, parent, ConstraintSet.START, 0)
                setVerticalBias(list, 0f)
            }
            applyTo(binding.root)
        }
    }

    /** Like the other screens, see SettingsTheme. */
    private fun isDarkMode() = when (LauncherPreferences.theme().colorTheme()) {
        ColorTheme.LIGHT -> false
        ColorTheme.DYNAMIC -> (resources.configuration.uiMode and
                Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

        else -> true
    }

    /** @param solidColor color of the whole window including system bars, null to show the wallpaper */
    @Suppress("DEPRECATION") // required to support API level < 30
    private fun applyWindowStyle(solidColor: Int?) {
        binding.root.fitsSystemWindows = solidColor == null
        window.setBackgroundDrawable((solidColor ?: Color.TRANSPARENT).toDrawable())
        window.statusBarColor = solidColor ?: Color.TRANSPARENT
        window.navigationBarColor = solidColor ?: Color.TRANSPARENT

        if (solidColor == null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
            window.decorView.systemUiVisibility =
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                        View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        } else {
            // the wallpaper must not shine through
            window.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
            window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
            window.decorView.systemUiVisibility = when {
                isDarkMode() -> 0
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ->
                    View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
                else -> View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            }
        }
        if (LauncherPreferences.display().hideNavigationBar()) hideNavigationBar()
    }

    /** Keeps the displayed session up to date and ends it when its time is over. */
    private suspend fun runSessionClock() {
        while (true) {
            focusController.tick()
            val state = focusController.repository.focusState
            if (state != FocusModeRepository.FocusState.INACTIVE) updateSessionInfo()
            delay(if (state == FocusModeRepository.FocusState.PAUSED) 1000L else 5000L)
        }
    }

    private fun onTargetClicked(target: HomeTarget) {
        when (target) {
            HomeTarget.COMPANION -> LauncherAction.COMMAND_CENTER.invoke(this)
            HomeTarget.FOCUS -> startActivity(Intent(this, FocusModeActivity::class.java))
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (sceneVisible) targets.onTouchEvent(event)
        return super.onTouchEvent(event)
    }

    /** What the fox says. Updated when the user returns and when the state changes. */
    @Composable
    private fun speech(player: PlayerState): String {
        var text by remember { mutableStateOf(FoxTalk.say(this, player)) }
        LifecycleResumeEffect(player) {
            text = FoxTalk.say(this@HomeActivity, player)
            onPauseOrDispose { }
        }
        return text
    }

    /** On devices with a keyboard, typing searches for an app. */
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val character = event?.unicodeChar?.toChar()
        if (character != null && character.isLetterOrDigit() &&
            !event.isCtrlPressed && !event.isAltPressed && !event.isMetaPressed
        ) {
            openAppsList(this, query = character.toString())
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        updateFocusLayout()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super<LauncherGestureActivity>.onCreate(savedInstanceState)
        super<UIObject>.onCreate()

        // Initialise layout
        binding = ActivityHomeBinding.inflate(layoutInflater)

        setContentView(binding.root)

        binding.buttonFallbackSettings.setOnClickListener {
            LauncherAction.SETTINGS.invoke(this)
        }
        
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            // The landscape extends below the system bars. Newer versions: see onResume()
            binding.root.setOnApplyWindowInsetsListener { _, insets -> insets }
        }

        binding.focusSessionInfo.setOnClickListener { onTargetClicked(HomeTarget.FOCUS) }
        binding.focusAppsList.layoutManager = LinearLayoutManager(this)

        targets = HomeTargets(binding.homeScene, ::onTargetClicked)
        val player = (application as Application).progressRepository.player
        binding.homeScene.setContent {
            SceneTheme {
                val state by player.collectAsStateWithLifecycle(PlayerState())
                if (sceneVisible || wallpaper != FoxWallpaper.PHONE) {
                    HomeScene(
                        state, freeRows.takeIf { sceneVisible }, wallpaper, targets,
                        speech = speech(state)
                    )
                }
            }
        }

        (application as Application).apps.observe(this) {
            if (focusController.repository.focusState != FocusModeRepository.FocusState.INACTIVE) {
                updateHome()
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) { runSessionClock() }
        }
    }

    override fun onStart() {
        super<LauncherGestureActivity>.onStart()
        super<UIObject>.onStart()
        
        // If the tutorial was not finished, start it
        if (!LauncherPreferences.internal().started()) {
            openTutorial(this)
        }

        LauncherPreferences.getSharedPreferences()
            .registerOnSharedPreferenceChangeListener(sharedPreferencesListener)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)

        if (hasFocus && LauncherPreferences.display().hideNavigationBar()) {
            hideNavigationBar()
        }
    }

    private fun updateSettingsFallbackButtonVisibility() {
        // If T Launcher settings can not be reached from any action bound to an enabled gesture,
        // show the fallback button.
        binding.buttonFallbackSettings.visibility = if (
            !Gesture.entries.any { g ->
                g.isEnabled() && Action.forGesture(g)?.canReachSettings() == true
            }
        ) {
            View.VISIBLE
        } else {
            View.GONE
        }
    }

    override fun getTheme(): Resources.Theme {
        return modifyTheme(super.getTheme())
    }

    override fun onPause() {
        try {
            (application as Application).appWidgetHost.stopListening()
        } catch (e: Exception) {
            // Throws a NullPointerException on Android 12 an earlier, see #172
            e.printStackTrace()
        }
        super.onPause()
    }

    /** Shown once after the update from a version which has changed the wallpaper of the device. */
    private fun offerWallpaper() {
        val preferences = LauncherPreferences.getSharedPreferences()
        if (!preferences.getBoolean(KEY_WALLPAPER_REPLACED, false)) return
        val shown = showFoxDialog(this) { close ->
            FoxDialog(
                stringResource(R.string.wallpaper_back_title), close, stringResource(R.string.wallpaper_back_text),
                confirm = stringResource(R.string.wallpaper_back_mine),
                onConfirm = {
                    close()
                    openWallpaperPicker()
                },
                dismiss = stringResource(R.string.tutorial_later)
            ) {
                QuietButton(stringResource(R.string.wallpaper_back_fox)) {
                    close()
                    startActivity(SettingsActivity.createIntent(this@HomeActivity, SettingsPage.HOME))
                }
            }
        }
        if (shown) preferences.edit { remove(KEY_WALLPAPER_REPLACED) }
    }

    override fun onResume() {
        super.onResume()
        offerWallpaper()
        updateSettingsFallbackButtonVisibility()

        // Whoever is back home doesn't need to be reminded anymore.
        VisitTimer.cancel(this)

        focusController.tick()
        FocusPlan.startIfDue(application as Application)
        updateHome()

        (application as Application).appWidgetHost.startListening()

        // Soft update check: runs at most once every 24 hours in the background.
        // Shows an optional dialog — user can dismiss and keep using the current version.
        UpdateChecker.checkForUpdate(this)
    }


    override fun onDestroy() {
        LauncherPreferences.getSharedPreferences()
            .unregisterOnSharedPreferenceChangeListener(sharedPreferencesListener)
        super.onDestroy()
    }

    override fun handleBack() {
        Gesture.BACK(this)
    }

    override fun getRootView(): View {
        return binding.root
    }

    override fun isHomeScreen(): Boolean {
        return true
    }

    private companion object {
        const val MINUTE_MS = 60_000L
    }
}
