package de.brittytino.android.launcher.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.game.PlayerState
import de.brittytino.android.launcher.ui.hub.label
import de.brittytino.android.launcher.ui.mascot.Mascot
import de.brittytino.android.launcher.ui.mascot.MascotMood
import de.brittytino.android.launcher.ui.settings.ProgressBar
import de.brittytino.android.launcher.ui.settings.TactileSurface
import de.brittytino.android.launcher.widgets.GRID_SIZE
import de.brittytino.android.launcher.preferences.theme.FoxWallpaper
import de.brittytino.android.launcher.widgets.WidgetPosition

/** The companion needs some space, below that it would just be clutter between the widgets. */
private const val MIN_FREE_ROWS = 5
private val MIN_HEIGHT = 200.dp

private val STATUS_HEIGHT = 92.dp
private val STATUS_WIDTH = 440.dp

/** Space above the companion for one line. A second one covers a bit of the sky. */
private val BUBBLE_HEIGHT = 34.dp
private val BUBBLE_MAX_HEIGHT = 160.dp

/** Where the feet of the companion are, as a fraction of its height. */
private const val FEET = 0.80f

/** There is nothing above the ears. */
private const val EARS = 0.09f

/** @return the largest range of rows which isn't covered by any widget, null if there is no space */
internal fun freeRows(widgets: List<WidgetPosition>): IntRange? {
    val occupied = BooleanArray(GRID_SIZE.toInt()) { row ->
        widgets.any { row >= it.y && row < it.y + it.height }
    }
    var best: IntRange? = null
    var start = 0
    for (row in 0..occupied.size) {
        if (row < occupied.size && !occupied[row]) continue
        if (row - start > (best?.count() ?: 0)) best = start until row
        start = row + 1
    }
    return best?.takeIf { it.count() >= MIN_FREE_ROWS }
}

/**
 * The scene behind the widgets of the home screen: the companion in its landscape.
 *
 * @param rows rows of the widget grid which are available to the companion, null to only show the
 * landscape
 * @param wallpaper the landscape, if it isn't the wallpaper of the device
 */
@Composable
internal fun HomeScene(
    player: PlayerState,
    rows: IntRange?,
    wallpaper: FoxWallpaper,
    targets: HomeTargets,
    speech: String? = null
) {
    // Large text is fine, but the elements have to fit between the widgets.
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale.coerceIn(0.85f, 1.5f))
    ) { Scene(player, rows, wallpaper, targets, speech) }
}

@Composable
private fun Scene(
    player: PlayerState,
    rows: IntRange?,
    wallpaper: FoxWallpaper,
    targets: HomeTargets,
    speech: String?
) {
    val textScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val statusHeight = STATUS_HEIGHT * textScale
    val bubbleHeight = if (speech == null) 0.dp else BUBBLE_HEIGHT * textScale
    val insets = WindowInsets.safeDrawing.asPaddingValues()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val cell = maxHeight / GRID_SIZE.toInt()
        val top = cell * (rows?.first ?: 0)
        val bottom = minOf(cell * (rows?.let { it.last + 1 } ?: 0), maxHeight - insets.calculateBottomPadding()) - 16.dp
        val height = bottom - top
        val visible = rows != null && height >= MIN_HEIGHT
        val wide = maxWidth > height * 1.5f

        val size = minOf(if (wide) height else height - statusHeight - 8.dp - bubbleHeight, maxWidth, 440.dp)
        val mascotTop = if (wide) bottom - size else bottom - statusHeight - 8.dp - size
        val mascotLeft = if (wide) (maxWidth - size - STATUS_WIDTH) / 2 else (maxWidth - size) / 2

        if (wallpaper != FoxWallpaper.PHONE) {
            Landscape(wallpaper, ground = if (visible) (mascotTop + size * FEET) / maxHeight else 0.82f)
        }
        if (!visible) return@BoxWithConstraints

        val description = stringResource(
            R.string.command_center_core_description,
            stringResource(player.rank.label), player.level, (player.levelProgress * 100).toInt()
        )
        Mascot(
            mood = MascotMood.IDLE,
            rank = player.rank,
            light = wallpaper.sky.light,
            modifier = Modifier
                .offset(mascotLeft, mascotTop)
                .size(size)
                .homeTarget(HomeTarget.COMPANION, targets, description)
        )
        Status(
            player, targets,
            Modifier
                .offset(
                    x = if (wide) mascotLeft + size else (maxWidth - minOf(STATUS_WIDTH, maxWidth - 32.dp)) / 2,
                    y = if (wide) bottom - statusHeight - 8.dp else bottom - statusHeight
                )
                .size(minOf(STATUS_WIDTH, maxWidth - 32.dp), statusHeight)
        )
        if (speech != null) {
            // above the head, or next to it if there is more space
            val bubbleBottom = if (wide) bottom - statusHeight - 16.dp else mascotTop + size * EARS
            Box(
                Modifier
                    .offset(if (wide) mascotLeft + size else 0.dp, bubbleBottom - BUBBLE_MAX_HEIGHT)
                    .size(if (wide) minOf(STATUS_WIDTH, maxWidth - 32.dp) else maxWidth, BUBBLE_MAX_HEIGHT)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.BottomCenter
            ) { SpeechBubble(speech, tail = !wide) }
        }
    }
}

@Composable
private fun Status(player: PlayerState, targets: HomeTargets, modifier: Modifier) {
    val textScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val colors = MaterialTheme.colorScheme
    Row(
        modifier
            .background(colors.surface, RoundedCornerShape(30.dp))
            .padding(start = 20.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.home_rank_level, stringResource(player.rank.label), player.level),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            ProgressBar(player.levelProgress)
            Spacer(Modifier.height(6.dp))
            val today = stringResource(R.string.home_minutes_today, player.todayMinutes)
            Text(
                if (player.streak > 0) {
                    val streak = pluralStringResource(
                        R.plurals.command_center_streak, player.streak, player.streak
                    )
                    "$streak · $today"
                } else {
                    today
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            Modifier
                .size(width = 104.dp * textScale.coerceAtMost(1.15f), height = 58.dp * textScale)
                .homeTarget(HomeTarget.FOCUS, targets, stringResource(R.string.command_center_start_focus))
        ) {
            TactileSurface(targets.pressed == HomeTarget.FOCUS, colors.primary) {
                Text(
                    stringResource(R.string.home_focus),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onPrimary,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/** Everything a clickable has, except for the touch events. See [HomeTargets]. */
private fun Modifier.homeTarget(
    target: HomeTarget,
    targets: HomeTargets,
    description: String
): Modifier = composed {
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    DisposableEffect(target) { onDispose { targets.remove(target) } }

    onGloballyPositioned { targets.place(target, it.boundsInRoot()) }
        .onKeyEvent {
            val enter = it.key == Key.Enter || it.key == Key.DirectionCenter || it.key == Key.NumPadEnter
            if (enter && it.type == KeyEventType.KeyUp) targets.click(target)
            enter
        }
        .focusable(interactionSource = interactions)
        .then(
            if (focused) Modifier.border(2.dp, MaterialTheme.colorScheme.tertiary, RoundedCornerShape(26.dp)) else Modifier
        )
        .semantics {
            contentDescription = description
            role = Role.Button
            onClick { targets.click(target); true }
        }
}
