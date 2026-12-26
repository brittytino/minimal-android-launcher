package de.brittytino.android.launcher.ui

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.SearchView
import androidx.core.graphics.createBitmap
import androidx.test.core.app.ApplicationProvider
import androidx.viewpager2.widget.ViewPager2
import de.brittytino.android.launcher.Application
import de.brittytino.android.launcher.R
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
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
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

        render<AppListActivity>("view_drawer")
        render<AppListActivity>("view_drawer_nothing_found") {
            it.findViewById<SearchView>(R.id.list_apps_searchview).setQuery("xyz", false)
        }
        settings("view_settings_actions", 0)
        settings("view_settings_launcher", 1)
        settings("view_settings_meta", 2)
        // the defaults of the settings screen are stored when it is opened
        assertEquals(Font.FOX, LauncherPreferences.theme().font())
        assertEquals(Font.FOX, LauncherPreferences.clock().font())
        assertEquals(Background.SOLID, LauncherPreferences.theme().background())

        render<SelectActionActivity>("view_select_action")
        render<SelectWidgetActivity>("view_select_widget")
        render<ManageWidgetPanelsActivity>("view_widget_panels")
        render<LegalInfoActivity>("view_legal")
        render<ReportCrashActivity>(
            "view_crash", Intent(app, ReportCrashActivity::class.java)
                .putExtra(EXTRA_CRASH_LOG, "java.lang.Exception")
        )
        render<AppLaunchDelayActivity>("view_delay")
        LauncherPreferences.leetcode().enabled(true)
        render<DeveloperPanelActivity>("view_developer")
        dialog("view_dialog")

        RuntimeEnvironment.setQualifiers("w852dp-h393dp-land-xhdpi")
        settings("view_settings_landscape", 1)
        RuntimeEnvironment.setQualifiers("w320dp-h533dp-port-hdpi")
        RuntimeEnvironment.setFontScale(1.3f)
        settings("view_settings_small", 1)
        RuntimeEnvironment.setFontScale(1f)

        RuntimeEnvironment.setQualifiers("w393dp-h852dp-xhdpi")
        LauncherPreferences.theme().colorTheme(ColorTheme.LIGHT)
        settings("view_settings_light", 1)
        dialog("view_dialog_light")
    }

    private fun dialog(name: String) = render<LegalInfoActivity>("view_dialog_background") {
        val dialog = AlertDialog.Builder(it, R.style.AlertDialogCustom)
            .setTitle(R.string.settings_meta_reset).setMessage(R.string.settings_meta_reset_confirm)
            .setPositiveButton(android.R.string.ok, null).setNegativeButton(android.R.string.cancel, null)
            .show()
        val view = dialog.window!!.decorView
        shadowOf(Looper.getMainLooper()).idle()
        save(name, createBitmap(view.width, view.height).also { b -> view.draw(Canvas(b)) })
        dialog.dismiss()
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

    private fun settings(name: String, tab: Int) = render<SettingsActivity>(name) {
        it.findViewById<ViewPager2>(R.id.settings_viewpager).setCurrentItem(tab, false)
    }
}
