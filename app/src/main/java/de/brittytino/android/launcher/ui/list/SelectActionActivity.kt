package de.brittytino.android.launcher.ui.list

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.brittytino.android.launcher.Application
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.actions.Action
import de.brittytino.android.launcher.actions.Gesture
import de.brittytino.android.launcher.actions.LauncherAction
import de.brittytino.android.launcher.actions.WidgetPanelAction
import de.brittytino.android.launcher.apps.AbstractDetailedAppInfo
import de.brittytino.android.launcher.apps.AppFilter
import de.brittytino.android.launcher.apps.AppInfo
import de.brittytino.android.launcher.preferences.LauncherPreferences
import de.brittytino.android.launcher.ui.components.AppIcon
import de.brittytino.android.launcher.ui.components.Chips
import de.brittytino.android.launcher.ui.components.FoxActivity
import de.brittytino.android.launcher.ui.components.FoxListScreen
import de.brittytino.android.launcher.ui.components.FoxRow
import de.brittytino.android.launcher.ui.components.SearchField
import de.brittytino.android.launcher.ui.components.listCard
import de.brittytino.android.launcher.ui.mascot.FoxHint
import de.brittytino.android.launcher.ui.settings.ActionIcon
import de.brittytino.android.launcher.widgets.FavoritesWidget

/**
 * The [SelectActionActivity] is used to select what a gesture does: open an app or one of [LauncherAction].
 */
class SelectActionActivity : FoxActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val gesture = intent.getStringExtra(KEY_FOR_GESTURE)?.let(Gesture::byId)
        val widgetId = intent.getIntExtra(KEY_FOR_WIDGET_ID, 0).takeIf { intent.hasExtra(KEY_FOR_WIDGET_ID) }
        val slot = intent.getIntExtra(KEY_FOR_WIDGET_SLOT, 0)
        setScreen {
            val apps by (application as Application).apps.observeAsState(emptyList())
            SelectActionScreen(
                gesture, apps, onBack = { finish() },
                onApp = { app ->
                    if (widgetId != null) setFavorite(widgetId, slot, app)
                    else gesture?.let { Action.setActionForGesture(it, app.getAction()) }
                    finish()
                },
                onAction = { action ->
                    gesture?.let {
                        action.showConfigurationDialog(this) { configured ->
                            Action.setActionForGesture(it, configured)
                            finish()
                        }
                    }
                }
            )
        }
    }

    private fun setFavorite(widgetId: Int, slot: Int, app: AbstractDetailedAppInfo) {
        val widgets = LauncherPreferences.widgets().widgets() ?: return
        val widget = widgets.find { it.id == widgetId } as? FavoritesWidget ?: return
        val info = app.getRawInfo() as? AppInfo ?: return
        // the user is stored to support work profiles
        widget.favorites[slot] = "${info.packageName}|${info.user}"
        LauncherPreferences.widgets().widgets(widgets.toMutableSet())
    }

    companion object {
        private const val KEY_FOR_GESTURE = "forGesture"
        private const val KEY_FOR_WIDGET_ID = "forWidgetId"
        private const val KEY_FOR_WIDGET_SLOT = "forWidgetSlot"

        fun selectAction(context: Context, gesture: Gesture) = context.startActivity(
            Intent(context, SelectActionActivity::class.java).putExtra(KEY_FOR_GESTURE, gesture.id)
        )

        fun selectForWidget(context: Context, widgetId: Int, slot: Int) = context.startActivity(
            Intent(context, SelectActionActivity::class.java)
                .putExtra(KEY_FOR_WIDGET_ID, widgetId).putExtra(KEY_FOR_WIDGET_SLOT, slot)
        )
    }
}

@Composable
fun SelectActionScreen(
    gesture: Gesture?,
    apps: List<AbstractDetailedAppInfo>,
    onBack: () -> Unit,
    onApp: (AbstractDetailedAppInfo) -> Unit,
    onAction: (Action) -> Unit
) {
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var showActions by rememberSaveable { mutableStateOf(false) }
    val found = remember(apps, query) {
        AppFilter(context, query, hiddenVisibility = AppFilter.Companion.AppSetVisibility.VISIBLE)(apps)
    }
    val actions = remember(query) {
        (LauncherAction.entries.filter { it.isAvailable(context) } + WidgetPanelAction(-1))
            .filter { it.label(context).contains(query.trim(), ignoreCase = true) }
    }
    FoxListScreen(
        gesture?.getDescription(context) ?: stringResource(R.string.settings_apps_choose), onBack,
        stringResource(R.string.fox_select_action),
        header = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SearchField(query, { query = it }, stringResource(R.string.delay_search))
                // only gestures can do something else than to open an app
                if (gesture != null) Chips(
                    listOf(false to stringResource(R.string.list_tab_app), true to stringResource(R.string.select_action_other)),
                    { it == showActions }
                ) { showActions = it }
            }
        }
    ) {
        if (showActions && gesture != null) {
            itemsIndexed(actions) { index, action ->
                FoxRow(
                    action.label(context), Modifier.listCard(index, actions.size).clickable { onAction(action) },
                    leading = { ActionIcon(action) }
                )
            }
            if (actions.isEmpty()) item { NothingFound() }
        } else {
            itemsIndexed(found, key = { _, app -> app.getRawInfo().serialize() }) { index, app ->
                FoxRow(
                    app.getCustomLabel(context), Modifier.listCard(index, found.size).clickable { onApp(app) },
                    leading = { AppIcon(app) }
                )
            }
            if (found.isEmpty() && apps.isNotEmpty()) item { NothingFound() }
        }
    }
}

@Composable
fun NothingFound() = FoxHint(stringResource(R.string.fox_nothing_found), pose = R.drawable.mascot_worried)
