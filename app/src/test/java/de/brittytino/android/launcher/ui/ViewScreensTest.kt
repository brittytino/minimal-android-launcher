package de.brittytino.android.launcher.ui

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.appcompat.widget.SearchView
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import androidx.test.core.app.ApplicationProvider
import de.brittytino.android.launcher.Application
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.actions.Gesture
import de.brittytino.android.launcher.actions.WidgetPanelAction
import de.brittytino.android.launcher.actions.lock.LauncherAccessibilityService
import de.brittytino.android.launcher.actions.lock.LockMethod
import de.brittytino.android.launcher.preferences.theme.FoxWallpaper
import de.brittytino.android.launcher.ui.settings.SettingsPage
import de.brittytino.android.launcher.ui.settings.SettingsTheme
import de.brittytino.android.launcher.ui.tutorial.TutorialScreen
import de.brittytino.android.launcher.ui.tutorial.TutorialStep
import de.brittytino.android.launcher.ui.widgets.manage.ManageWidgetsActivity
import de.brittytino.android.launcher.widgets.WidgetPanel
import de.brittytino.android.launcher.widgets.updateWidgetPanel
import de.brittytino.android.launcher.apps.AppInfo
import de.brittytino.android.launcher.apps.DetailedAppInfo
import de.brittytino.android.launcher.ui.list.apps.showAppMenu
import de.brittytino.android.launcher.leetcode.ui.DeveloperPanelActivity
import de.brittytino.android.launcher.preferences.LauncherPreferences
import de.brittytino.android.launcher.preferences.theme.Background
import de.brittytino.android.launcher.preferences.theme.ColorTheme
import de.brittytino.android.launcher.preferences.theme.Font
import de.brittytino.android.launcher.ui.list.AppListActivity
import de.brittytino.android.launcher.ui.list.SelectActionActivity
import de.brittytino.android.launcher.ui.settings.SettingsActivity
import de.brittytino.android.launcher.ui.settings.delay.AppLaunchDelayActivity
import de.brittytino.android.launcher.ui.widgets.manage.ManageWidgetPanelsActivity
import de.brittytino.android.launcher.ui.widgets.manage.SelectWidgetActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog
import java.io.File
import java.util.concurrent.TimeUnit

/** Like [ScreensTest], for the screens which are made of views. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "w393dp-h852dp-xhdpi")
class ViewScreensTest {
    private val app: Application = ApplicationProvider.getApplicationContext()

    /** A single test, because the application can only be started once per process. */
    @Test
    fun screens() {
        LauncherPreferences.internal().started(true)
        LauncherPreferences.functionality().searchAutoOpenKeyboard(false)

        shadowOf(Looper.getMainLooper()).idleFor(1, TimeUnit.SECONDS)
        app.apps.value = listOf("Browser", "Calendar", "Camera", "Clock", "Feed", "Mail", "Maps", "Music", "Notes", "Photos")
            .mapIndexed { index, label ->
                val color = Color.HSVToColor(floatArrayOf(index * 36f, 0.6f, 0.9f))
                DetailedAppInfo(AppInfo("com.example.$label", "Main", 0), label, color.toDrawable(), false)
            }
        val feed = app.apps.value!![4]

        render<AppListActivity>("view_drawer")
        dialog("dialog_app_menu") { showAppMenu(it, it.findViewById(android.R.id.content), feed) }
        render<AppListActivity>("view_drawer_nothing_found") {
            it.findViewById<SearchView>(R.id.list_apps_searchview).setQuery("xyz", false)
        }
        LauncherPreferences.mindful().planEnabled(true)
        LauncherPreferences.leetcode().enabled(true)
        SettingsPage.entries.forEach { settings("settings_${it.name.lowercase()}", it) }
        assertEquals(Font.FOX, LauncherPreferences.theme().font())
        assertEquals(Font.FOX, LauncherPreferences.clock().font())
        assertEquals(Background.SOLID, LauncherPreferences.theme().background())
        assertEquals(FoxWallpaper.PHONE, LauncherPreferences.scene().wallpaper())

        val gesture = Gesture.SWIPE_UP
        render<SelectActionActivity>(
            "view_select_action", Intent(app, SelectActionActivity::class.java).putExtra("forGesture", gesture.id)
        )
        render<SelectWidgetActivity>("view_select_widget")
        updateWidgetPanel(WidgetPanel(WidgetPanel.allocateId(), "Weather and mail"))
        render<ManageWidgetPanelsActivity>("view_widget_panels")
        render<ManageWidgetsActivity>("view_widgets")
        TutorialStep.entries.forEach { step ->
            LauncherPreferences.internal().started(false)
            screen("tutorial_${step.name.lowercase()}") { TutorialScreen({}, step) }
            LauncherPreferences.internal().started(true)
        }
        render<LegalInfoActivity>("view_legal")
        render<ReportCrashActivity>(
            "view_crash", Intent(app, ReportCrashActivity::class.java)
                .putExtra(EXTRA_CRASH_LOG, "java.lang.Exception")
        )
        render<AppLaunchDelayActivity>("view_delay")
        render<DeveloperPanelActivity>("view_developer")
        dialogs("dialog")

        RuntimeEnvironment.setQualifiers("w852dp-h393dp-land-xhdpi")
        settings("landscape_settings", SettingsPage.HUB)
        dialogs("landscape_dialog")
        RuntimeEnvironment.setQualifiers("w320dp-h533dp-port-hdpi")
        RuntimeEnvironment.setFontScale(1.5f)
        SettingsPage.entries.forEach { settings("small_${it.name.lowercase()}", it) }
        dialogs("small_dialog")
        RuntimeEnvironment.setFontScale(1f)

        RuntimeEnvironment.setQualifiers("w393dp-h852dp-xhdpi")
        LauncherPreferences.theme().colorTheme(ColorTheme.LIGHT)
        settings("light_hub", SettingsPage.HUB)
        settings("light_drawer", SettingsPage.DRAWER)
        dialogs("light_dialog")
    }

    /** Every dialog which is opened from a place that isn't made with Compose. */
    private fun dialogs(name: String) {
        dialog("${name}_lock_method") { LockMethod.chooseMethod(it) }
        dialog("${name}_consent") { LauncherAccessibilityService.showEnableDialog(it) }
        dialog("${name}_panel") { WidgetPanelAction(-1).showConfigurationDialog(it) {} }
    }

    private fun dialog(name: String, show: (Activity) -> Unit) =
        Robolectric.buildActivity(ManageWidgetsActivity::class.java, Intent(app, ManageWidgetsActivity::class.java)).use {
            // the most difficult host: a plain activity
            it.setup()
            show(it.get())
            shadowOf(Looper.getMainLooper()).idleFor(1, TimeUnit.SECONDS)
            val dialog = ShadowDialog.getLatestDialog()
            assertTrue("$name isn't shown", dialog?.isShowing == true)
            val view = dialog.window!!.decorView
            save(name, createBitmap(view.width, view.height).also { b -> view.draw(Canvas(b)) })
        }

    private fun screen(name: String, content: @Composable () -> Unit) =
        Robolectric.buildActivity(ComponentActivity::class.java).use {
            it.setup()
            it.get().setContent { SettingsTheme(content = content) }
            shadowOf(Looper.getMainLooper()).idleFor(1, TimeUnit.SECONDS)
            val view = it.get().window.decorView
            save(name, createBitmap(view.width, view.height).also { b -> view.draw(Canvas(b)) })
        }

    private inline fun <reified A : Activity> render(
        name: String, intent: Intent? = null, crossinline prepare: (A) -> Unit = {}
    ) {
        val start = intent ?: Intent(app, A::class.java)
        Robolectric.buildActivity(A::class.java, start).use {
            it.setup()
            prepare(it.get())
            shadowOf(Looper.getMainLooper()).idleFor(1, TimeUnit.SECONDS)
            val view = it.get().window.decorView
            save(name, createBitmap(view.width, view.height).also { b -> view.draw(Canvas(b)) })
        }
    }

    private fun save(name: String, bitmap: Bitmap) {
        val file = File("build/outputs/screens/$name.png").also { it.parentFile?.mkdirs() }
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun settings(name: String, page: SettingsPage) =
        render<SettingsActivity>(name, SettingsActivity.createIntent(app, page))
}
