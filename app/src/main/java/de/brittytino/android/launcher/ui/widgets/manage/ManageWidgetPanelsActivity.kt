package de.brittytino.android.launcher.ui.widgets.manage

import android.content.Intent
import android.os.Bundle
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.preferences.LauncherPreferences
import de.brittytino.android.launcher.ui.components.FoxActivity
import de.brittytino.android.launcher.ui.components.FoxCard
import de.brittytino.android.launcher.ui.components.FoxDialog
import de.brittytino.android.launcher.ui.components.FoxRow
import de.brittytino.android.launcher.ui.components.FoxScrollScreen
import de.brittytino.android.launcher.ui.components.FoxTextField
import de.brittytino.android.launcher.ui.components.RowDivider
import de.brittytino.android.launcher.ui.components.RowIcon
import de.brittytino.android.launcher.ui.components.preference
import de.brittytino.android.launcher.ui.settings.TactileButton
import de.brittytino.android.launcher.widgets.WidgetPanel
import de.brittytino.android.launcher.widgets.updateWidgetPanel

/** Lists all widget panels except for the home screen. */
class ManageWidgetPanelsActivity : FoxActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setScreen {
            WidgetPanelsScreen(::finish) { panel ->
                startActivity(Intent(this, ManageWidgetsActivity::class.java).putExtra(EXTRA_PANEL_ID, panel.id))
            }
        }
    }
}

@Composable
private fun WidgetPanelsScreen(onBack: () -> Unit, onOpen: (WidgetPanel) -> Unit) {
    val context = LocalContext.current
    val panels by preference { LauncherPreferences.widgets().customPanels().orEmpty().sortedBy { it.id } }
    // -1: a new one
    var editing by remember { mutableStateOf<Int?>(null) }
    var deleting by remember { mutableStateOf<WidgetPanel?>(null) }
    FoxScrollScreen(
        stringResource(R.string.widget_panels_title), onBack, stringResource(R.string.fox_widget_panels),
        bottom = {
            TactileButton({ editing = -1 }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.content_description_add_widget_panel)) }
        }
    ) {
        if (panels.isEmpty()) {
            Text(stringResource(R.string.panels_none), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else FoxCard {
            panels.forEachIndexed { index, panel ->
                if (index > 0) RowDivider()
                val count = panel.getWidgets().size
                FoxRow(
                    panel.label, Modifier.clickable { onOpen(panel) },
                    pluralStringResource(R.plurals.widget_panel_number_of_widgets, count, count),
                    leading = { RowIcon(Icons.Rounded.Widgets) },
                    trailing = {
                        Row {
                            IconButton({ editing = panel.id }) {
                                Icon(Icons.Rounded.Edit, stringResource(R.string.manage_widget_panels_rename), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton({ deleting = panel }) {
                                Icon(Icons.Rounded.Delete, stringResource(R.string.manage_widget_panels_delete), tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                )
            }
        }
    }
    editing?.let { id ->
        val panelId = remember(id) { if (id < 0) WidgetPanel.allocateId() else id }
        val default = stringResource(R.string.widget_panel_default_name, panelId)
        var name by remember(id) { mutableStateOf(WidgetPanel.byId(id)?.label ?: default) }
        FoxDialog(
            stringResource(if (id < 0) R.string.dialog_create_widget_panel_title else R.string.manage_widget_panels_rename),
            { editing = null }, fox = false,
            onConfirm = {
                updateWidgetPanel(WidgetPanel(panelId, name.trim().ifEmpty { default }))
                editing = null
            }
        ) { FoxTextField(name, { name = it }, placeholder = default) }
    }
    deleting?.let { panel ->
        FoxDialog(
            stringResource(R.string.panel_delete_title, panel.label), { deleting = null }, stringResource(R.string.panel_delete_text),
            pose = R.drawable.mascot_worried, danger = true, confirm = stringResource(R.string.manage_widget_panels_delete),
            onConfirm = {
                panel.delete(context)
                deleting = null
            }
        )
    }
}
