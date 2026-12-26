package de.brittytino.android.launcher.ui.settings

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import de.brittytino.android.launcher.ui.components.FoxActivity

enum class SettingsPage { HUB, HOME, GESTURES, DRAWER, HELPERS, PLAN, LOOK, BACKUP, ABOUT, GOODBYE }

/** One overview with a page for each topic. */
class SettingsActivity : FoxActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val start = intent.getStringExtra(EXTRA_PAGE)
            ?.let { name -> SettingsPage.entries.firstOrNull { it.name == name } } ?: SettingsPage.HUB
        setScreen { SettingsScreen(start) { finish() } }
    }

    companion object {
        private const val EXTRA_PAGE = "page"

        fun createIntent(context: Context, page: SettingsPage): Intent =
            Intent(context, SettingsActivity::class.java).putExtra(EXTRA_PAGE, page.name)
    }
}

@Composable
fun SettingsScreen(start: SettingsPage, onClose: () -> Unit) {
    var page by rememberSaveable { mutableStateOf(start) }
    // the overview returns to where it was scrolled to
    val states = rememberSaveableStateHolder()
    val back = { if (page == start) onClose() else page = SettingsPage.HUB }
    BackHandler(enabled = page != start) { page = SettingsPage.HUB }

    AnimatedContent(
        page, label = "page",
        transitionSpec = {
            val direction = if (targetState == SettingsPage.HUB) -1 else 1
            (slideInHorizontally { it / 8 * direction } + fadeIn()) togetherWith fadeOut()
        }
    ) { current ->
        states.SaveableStateProvider(current) {
            when (current) {
                SettingsPage.HUB -> HubPage({ page = it }, onClose)
                SettingsPage.HOME -> HomePage(back)
                SettingsPage.GESTURES -> GesturesPage(back)
                SettingsPage.DRAWER -> DrawerPage(back)
                SettingsPage.HELPERS -> HelpersPage(back)
                SettingsPage.PLAN -> PlanPage(back)
                SettingsPage.LOOK -> LookPage(back)
                SettingsPage.BACKUP -> BackupPage(back)
                SettingsPage.ABOUT -> AboutPage(back)
                SettingsPage.GOODBYE -> GoodbyePage(back)
            }
        }
    }
}
