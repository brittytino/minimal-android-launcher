package de.brittytino.android.launcher.ui.widgets.manage

import android.appwidget.AppWidgetManager
import de.brittytino.android.launcher.ui.components.TintedDrawable
import de.brittytino.android.launcher.ui.components.SearchField
import de.brittytino.android.launcher.ui.components.FoxRow
import de.brittytino.android.launcher.ui.components.FoxListScreen
import de.brittytino.android.launcher.ui.components.FoxCard
import de.brittytino.android.launcher.ui.components.FoxActivity
import de.brittytino.android.launcher.ui.components.DrawableIcon
import de.brittytino.android.launcher.widgets.LauncherFavoritesWidgetProvider
import de.brittytino.android.launcher.widgets.FavoritesWidget
import de.brittytino.android.launcher.ui.list.NothingFound
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Modifier
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.Composable
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.clickable
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.content.res.Resources
import android.os.Build
import android.os.Bundle
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import de.brittytino.android.launcher.Application
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.ui.UIObject
import de.brittytino.android.launcher.widgets.ClockWidget
import de.brittytino.android.launcher.widgets.LauncherAppWidgetProvider
import de.brittytino.android.launcher.widgets.LauncherClockWidgetProvider
import de.brittytino.android.launcher.widgets.LauncherWidgetProvider
import de.brittytino.android.launcher.widgets.WidgetPanel
import de.brittytino.android.launcher.widgets.WidgetPosition
import de.brittytino.android.launcher.widgets.bindAppWidgetOrRequestPermission
import de.brittytino.android.launcher.widgets.generateInternalId
import de.brittytino.android.launcher.widgets.getAppWidgetProviders
import de.brittytino.android.launcher.widgets.updateWidget


private const val REQUEST_WIDGET_PERMISSION = 29

/**
 *  This activity lets the user pick an app widget to add.
 *  It provides an interface similar to [android.appwidget.AppWidgetManager.ACTION_APPWIDGET_PICK],
 *  but shows more information and also shows widgets from other user profiles.
 */
class SelectWidgetActivity : FoxActivity() {
    var widgetPanelId: Int = WidgetPanel.HOME.id

    private fun tryBindWidget(info: LauncherWidgetProvider) {
        when (info) {
            is LauncherAppWidgetProvider -> {
                val widgetId =
                    (applicationContext as Application).appWidgetHost.allocateAppWidgetId()
                if (bindAppWidgetOrRequestPermission(
                        this,
                        info.info,
                        widgetId,
                        REQUEST_WIDGET_PERMISSION
                    )
                ) {
                    setResult(
                        RESULT_OK,
                        Intent().also {
                            it.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                            it.putExtra(EXTRA_PANEL_ID, widgetPanelId)
                        }
                    )
                    finish()
                }
            }
            is LauncherFavoritesWidgetProvider -> {
                updateWidget(FavoritesWidget(generateInternalId(), WidgetPosition(1, 9, 10, 2), widgetPanelId))
                finish()
            }

            is LauncherClockWidgetProvider -> {
                updateWidget(ClockWidget(generateInternalId(), WidgetPosition(0, 4, 12, 3), widgetPanelId))
                finish()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        widgetPanelId = intent.getIntExtra(EXTRA_PANEL_ID, WidgetPanel.HOME.id)
        setResult(RESULT_CANCELED)
        setScreen {
            // The previews are large and there may be hundreds of them.
            val widgets by produceState(emptyList<LauncherWidgetProvider>()) {
                value = withContext(Dispatchers.Default) { getAppWidgetProviders(this@SelectWidgetActivity) }
            }
            SelectWidgetScreen(widgets, ::finish, ::tryBindWidget)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == REQUEST_WIDGET_PERMISSION && resultCode == RESULT_OK) {
            data ?: return
            val provider = (data.getSerializableExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER) as? AppWidgetProviderInfo) ?: return
            tryBindWidget(LauncherAppWidgetProvider(provider, this))
        }
    }
}

@Composable
private fun SelectWidgetScreen(
    widgets: List<LauncherWidgetProvider>, onBack: () -> Unit, onSelect: (LauncherWidgetProvider) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    val found = remember(widgets, query) {
        widgets.filter { it.label?.contains(query.trim(), ignoreCase = true) == true }
    }
    FoxListScreen(
        stringResource(R.string.select_widget_title), onBack, stringResource(R.string.fox_select_widget),
        header = { SearchField(query, { query = it }, stringResource(R.string.select_widget_search)) }
    ) {
        items(found) { widget ->
            FoxCard(Modifier.padding(bottom = 12.dp).clickable { onSelect(widget) }) {
                FoxRow(
                    widget.label.toString(), summary = widget.description?.toString(),
                    leading = {
                        if (widget is LauncherAppWidgetProvider) DrawableIcon(widget.icon)
                        else TintedDrawable(widget.icon, 32.dp)
                    }
                )
                widget.previewImage?.let { preview ->
                    AndroidView(
                        { ImageView(it).apply { adjustViewBounds = true } },
                        Modifier.fillMaxWidth().heightIn(max = 180.dp).padding(start = 18.dp, end = 18.dp, bottom = 16.dp),
                        update = { it.setImageDrawable(preview) }
                    )
                }
            }
        }
        if (found.isEmpty() && widgets.isNotEmpty()) item { NothingFound() }
    }
}
