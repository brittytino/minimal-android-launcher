package de.brittytino.android.launcher.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.game.PlayerState
import de.brittytino.android.launcher.ui.hub.label
import de.brittytino.android.launcher.ui.hub.toCoreModel
import de.brittytino.android.launcher.ui.scene3d.Core3D
import de.brittytino.android.launcher.ui.scene3d.DustField
import de.brittytino.android.launcher.ui.scene3d.SceneClock
import de.brittytino.android.launcher.ui.scene3d.rememberSceneClock
import de.brittytino.android.launcher.widgets.GRID_SIZE
import de.brittytino.android.launcher.widgets.WidgetPosition

/** The core needs some space, below that it would just be clutter between the widgets. */
private const val MIN_FREE_ROWS = 5
private val MIN_HEIGHT = 200.dp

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
 * The scene behind the widgets of the home screen.
 *
 * @param rows rows of the widget grid which are available to the core, null to only show the backdrop
 * @param backdrop whether the scene is drawn on its own dark backdrop or on the wallpaper
 */
@Composable
fun HomeScene(
    player: PlayerState,
    rows: IntRange?,
    backdrop: Boolean,
    targets: HomeTargets,
    clock: SceneClock = rememberSceneClock()
) {
    if (backdrop) Dust(clock)
    if (rows == null) return

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val cell = maxHeight / GRID_SIZE.toInt()
        val height = cell * rows.count()
        if (height < MIN_HEIGHT) return@BoxWithConstraints
        val wide = maxWidth > height * 1.35f

        Box(
            Modifier
                .offset(y = cell * rows.first)
                .fillMaxWidth()
                .height(height)
                // only has an effect where the area touches a system bar
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            if (wide) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(40.dp)
                ) {
                    Core(player, targets, clock, Modifier.fillMaxHeight().heightIn(max = 420.dp))
                    Column(Modifier.widthIn(max = 280.dp)) {
                        Status(player, backdrop, Alignment.Start, targets)
                    }
                }
            } else {
                Column(
                    Modifier.fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Core(player, targets, clock, Modifier.weight(1f, fill = false).widthIn(max = 420.dp))
                    Status(player, backdrop, Alignment.CenterHorizontally, targets)
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun Dust(clock: SceneClock) {
    val dust = remember { DustField() }
    val color = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    Canvas(Modifier.fillMaxSize()) {
        drawIntoCanvas {
            dust.draw(
                it.nativeCanvas, size.width, size.height, density,
                clock.time, clock.tilt.x, clock.tilt.y, color
            )
        }
    }
}

@Composable
private fun Core(player: PlayerState, targets: HomeTargets, clock: SceneClock, modifier: Modifier) {
    val description = stringResource(
        R.string.command_center_core_description,
        stringResource(player.rank.label), player.level, (player.levelProgress * 100).toInt()
    )
    Core3D(
        player.toCoreModel(),
        modifier
            .aspectRatio(1f)
            .homeTarget(HomeTarget.CORE, targets, CircleShape)
            .semantics { contentDescription = description },
        clock = clock
    )
}

@Composable
private fun Status(
    player: PlayerState,
    backdrop: Boolean,
    alignment: Alignment.Horizontal,
    targets: HomeTargets
) {
    val colors = MaterialTheme.colorScheme
    // The wallpaper may have any color.
    val shadow = if (backdrop) null else Shadow(Color.Black, blurRadius = 8f)
    val secondary = if (backdrop) colors.onSurfaceVariant else colors.onBackground

    Column(horizontalAlignment = alignment) {
        Text(
            stringResource(R.string.home_rank_level, stringResource(player.rank.label), player.level),
            style = MaterialTheme.typography.titleMedium.copy(shadow = shadow),
            fontWeight = FontWeight.SemiBold,
            color = colors.onBackground
        )
        Spacer(Modifier.height(2.dp))
        val today = pluralStringResource(
            R.plurals.home_minutes_today, player.todayMinutes, player.todayMinutes
        )
        Text(
            if (player.streak > 0) {
                val streak = pluralStringResource(
                    R.plurals.command_center_streak, player.streak, player.streak
                )
                "$streak · $today"
            } else {
                today
            },
            style = MaterialTheme.typography.bodyMedium.copy(shadow = shadow),
            color = secondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(16.dp))
        Box(
            Modifier
                .homeTarget(HomeTarget.FOCUS, targets, CircleShape)
                .background(colors.primary.copy(alpha = if (backdrop) 0.14f else 0.9f), CircleShape)
                .border(1.dp, colors.primary.copy(alpha = 0.45f), CircleShape)
                .heightIn(min = 48.dp)
                .padding(horizontal = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                stringResource(R.string.command_center_start_focus),
                style = MaterialTheme.typography.titleSmall,
                color = if (backdrop) colors.primary else colors.onPrimary
            )
        }
    }
}

/** Everything a clickable has, except for the touch events. See [HomeTargets]. */
private fun Modifier.homeTarget(
    target: HomeTarget,
    targets: HomeTargets,
    shape: RoundedCornerShape
): Modifier = composed {
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        if (targets.pressed == target) 0.94f else 1f,
        spring(dampingRatio = 0.5f, stiffness = 420f),
        label = "press"
    )
    DisposableEffect(target) { onDispose { targets.remove(target) } }

    onGloballyPositioned { targets.place(target, it.boundsInRoot()) }
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .onKeyEvent {
            val enter = it.key == Key.Enter || it.key == Key.DirectionCenter || it.key == Key.NumPadEnter
            if (enter && it.type == KeyEventType.KeyUp) targets.click(target)
            enter
        }
        .focusable(interactionSource = interactions)
        .then(
            if (focused) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape) else Modifier
        )
        .semantics {
            role = Role.Button
            onClick { targets.click(target); true }
        }
}
