package de.brittytino.android.launcher.ui.settings

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.actions.Action
import de.brittytino.android.launcher.actions.AppAction
import de.brittytino.android.launcher.actions.Gesture
import de.brittytino.android.launcher.actions.ShortcutAction
import de.brittytino.android.launcher.actions.lock.LockMethod
import de.brittytino.android.launcher.preferences.LauncherPreferences
import de.brittytino.android.launcher.ui.components.DrawableIcon
import de.brittytino.android.launcher.ui.components.FoxCard
import de.brittytino.android.launcher.ui.components.FoxRow
import de.brittytino.android.launcher.ui.components.FoxScrollScreen
import de.brittytino.android.launcher.ui.components.LinkRow
import de.brittytino.android.launcher.ui.components.RowDivider
import de.brittytino.android.launcher.ui.components.SectionTitle
import de.brittytino.android.launcher.ui.components.SliderRow
import de.brittytino.android.launcher.ui.components.SwitchRow
import de.brittytino.android.launcher.ui.components.TintedDrawable
import de.brittytino.android.launcher.ui.components.preference
import de.brittytino.android.launcher.ui.list.SelectActionActivity

/** The most useful gestures come first. */
internal val GESTURE_GROUPS: List<Pair<Int, List<Gesture>>> = run {
    val taps = listOf(Gesture.TIME, Gesture.DATE, Gesture.DOUBLE_CLICK, Gesture.LONG_CLICK, Gesture.BACK, Gesture.VOLUME_UP, Gesture.VOLUME_DOWN)
    val swipes = listOf(Gesture.SWIPE_UP, Gesture.SWIPE_DOWN, Gesture.SWIPE_LEFT, Gesture.SWIPE_RIGHT)
    val rest = Gesture.entries - taps.toSet() - swipes.toSet()
    listOf(
        R.string.gestures_swipes to swipes,
        R.string.gestures_taps to taps,
        R.string.gestures_two_fingers to rest.filter { it.isDoubleVariant() },
        R.string.gestures_edges to rest.filter { it.isEdgeVariant() },
        R.string.gestures_shapes to rest.filter { !it.isDoubleVariant() && !it.isEdgeVariant() }
    )
}

/** An app icon keeps its colors, the symbols of the launcher adapt to the theme. */
@Composable
internal fun ActionIcon(action: Action?) {
    val context = LocalContext.current
    if (action is AppAction || action is ShortcutAction) {
        DrawableIcon(action.getIconAndContentDescription(context).first)
    } else {
        val colors = MaterialTheme.colorScheme
        Box(
            Modifier.size(44.dp).background(colors.primary.copy(alpha = if (action == null) 0.08f else 0.16f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (action == null) {
                Icon(Icons.Rounded.Add, null, tint = colors.primary)
            } else {
                TintedDrawable(action.getIconAndContentDescription(context).first)
            }
        }
    }
}

@Composable
internal fun GestureRow(gesture: Gesture, onClick: () -> Unit) {
    val context = LocalContext.current
    val action by preference { Action.forGesture(gesture) }
    FoxRow(
        gesture.getDescription(context), Modifier.clickable(onClick = onClick),
        action?.getIconAndContentDescription(context)?.second ?: stringResource(R.string.gestures_nothing),
        leading = { ActionIcon(action) },
        trailing = action?.let {
            {
                IconButton({ Action.clearActionForGesture(gesture) }) {
                    Icon(
                        Icons.Rounded.Close, stringResource(R.string.content_description_settings_actions_row_button_remove),
                        tint = LocalContentColor.current.copy(alpha = 0.6f)
                    )
                }
            }
        }
    )
}

@Composable
internal fun GesturesPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val enabled = LauncherPreferences.enabled_gestures()
    val twoFingers by preference { enabled.doubleSwipe() }
    val edges by preference { enabled.edgeSwipe() }
    val width by preference { enabled.edgeSwipeEdgeWidth() }
    FoxScrollScreen(stringResource(R.string.settings_page_gestures), onBack, stringResource(R.string.fox_settings_actions)) {
        GESTURE_GROUPS.forEach { (title, gestures) ->
            SectionTitle(stringResource(title))
            FoxCard {
                when (title) {
                    R.string.gestures_two_fingers -> SwitchRow(
                        stringResource(R.string.settings_enabled_gestures_double_swipe), twoFingers,
                        stringResource(R.string.settings_enabled_gestures_double_swipe_summary)
                    ) { enabled.doubleSwipe(it) }

                    R.string.gestures_edges -> {
                        SwitchRow(
                            stringResource(R.string.settings_enabled_gestures_edge_swipe), edges,
                            stringResource(R.string.settings_enabled_gestures_edge_swipe_summary)
                        ) { enabled.edgeSwipe(it) }
                        if (edges) {
                            RowDivider()
                            SliderRow(
                                stringResource(R.string.settings_enabled_gestures_edge_swipe_edge_width), width, 1..33,
                                { "$it %" }) { enabled.edgeSwipeEdgeWidth(it) }
                        }
                    }
                }
                val first = title != R.string.gestures_two_fingers && title != R.string.gestures_edges
                val visible = when (title) {
                    R.string.gestures_two_fingers -> twoFingers
                    R.string.gestures_edges -> edges
                    else -> true
                }
                if (visible) gestures.forEachIndexed { index, gesture ->
                    if (!first || index > 0) RowDivider()
                    GestureRow(gesture) { SelectActionActivity.selectAction(context, gesture) }
                }
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            SectionTitle(stringResource(R.string.list_other_lock_screen))
            FoxCard {
                LinkRow(
                    stringResource(R.string.settings_actions_lock_method), icon = Icons.Rounded.Lock
                ) { LockMethod.chooseMethod(context) }
            }
        }
    }
}
