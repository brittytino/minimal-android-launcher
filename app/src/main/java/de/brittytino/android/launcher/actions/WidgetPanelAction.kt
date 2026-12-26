package de.brittytino.android.launcher.actions

import android.app.Activity
import de.brittytino.android.launcher.ui.widgets.manage.ManageWidgetPanelsActivity
import de.brittytino.android.launcher.preferences.LauncherPreferences
import de.brittytino.android.launcher.ui.components.showFoxDialog
import de.brittytino.android.launcher.ui.components.LinkRow
import de.brittytino.android.launcher.ui.components.FoxDialog
import de.brittytino.android.launcher.ui.components.FoxCard
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.Icons
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.widget.Toast
import androidx.core.content.res.ResourcesCompat
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.ui.widgets.WidgetPanelActivity
import de.brittytino.android.launcher.ui.widgets.manage.EXTRA_PANEL_ID
import de.brittytino.android.launcher.widgets.WidgetPanel
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@SerialName("action:panel")
class WidgetPanelAction(val widgetPanelId: Int) : Action {

    override fun invoke(context: Context, rect: Rect?): Boolean {

        if (context is WidgetPanelActivity) {
            if (context.widgetPanelId == widgetPanelId) {
                context.finish()
                return true
            }
        }

        if (WidgetPanel.byId(this.widgetPanelId) == null) {
            Toast.makeText(context, R.string.alert_widget_panel_not_found, Toast.LENGTH_LONG).show()
        } else {
            context.startActivity(Intent(context, WidgetPanelActivity::class.java).also {
                it.putExtra(EXTRA_PANEL_ID, this.widgetPanelId)
            })
        }
        return true
    }

    override fun label(context: Context): String {
        return WidgetPanel.byId(widgetPanelId)?.label
            ?: context.getString(R.string.list_other_open_widget_panel)
    }

    override fun isAvailable(context: Context): Boolean {
        return true
    }

    override fun canReachSettings(): Boolean {
        return false
    }

    override fun getIcon(context: Context): Drawable? {
        return ResourcesCompat.getDrawable(
            context.resources,
            R.drawable.baseline_widgets_24,
            context.theme
        )
    }

    override fun showConfigurationDialog(context: Context, onSuccess: (Action) -> Unit) {
        showFoxDialog(context) { close ->
            val panels = LauncherPreferences.widgets().customPanels().orEmpty().sortedBy { it.id }
            FoxDialog(
                stringResource(R.string.dialog_select_widget_panel_title), close,
                if (panels.isEmpty()) stringResource(R.string.panels_none) else null,
                confirm = if (panels.isEmpty()) stringResource(R.string.settings_widgets_custom_panels) else null,
                onConfirm = {
                    close()
                    context.startActivity(Intent(context, ManageWidgetPanelsActivity::class.java))
                }
            ) {
                if (panels.isNotEmpty()) FoxCard {
                    panels.forEach { panel ->
                        val count = panel.getWidgets().size
                        LinkRow(
                            panel.label,
                            pluralStringResource(R.plurals.widget_panel_number_of_widgets, count, count),
                            Icons.Rounded.Widgets
                        ) {
                            close()
                            onSuccess(WidgetPanelAction(panel.id))
                        }
                    }
                }
            }
        }
    }
}
