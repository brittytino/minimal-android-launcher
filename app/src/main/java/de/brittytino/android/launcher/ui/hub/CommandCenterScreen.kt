package de.brittytino.android.launcher.ui.hub

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.game.BadgeProgress
import de.brittytino.android.launcher.game.DayFocus
import de.brittytino.android.launcher.game.MissionProgress
import de.brittytino.android.launcher.game.PlayerState
import de.brittytino.android.launcher.game.Progression
import de.brittytino.android.launcher.ui.mascot.Mascot
import de.brittytino.android.launcher.ui.mascot.MascotMood
import de.brittytino.android.launcher.ui.settings.ProgressBar
import de.brittytino.android.launcher.ui.settings.TactileButton
import de.brittytino.android.launcher.ui.settings.tiltOnPress
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private val TWO_PANE_MIN_WIDTH = 720.dp

/** @param mostOpened labels of the apps opened most often today and how often they were opened */
@Composable
fun CommandCenterScreen(
    player: PlayerState,
    mostOpened: List<Pair<String, Int>>,
    focusRunning: Boolean,
    onFocus: () -> Unit,
    onManageDelays: () -> Unit,
    onClose: () -> Unit
) {
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
    ) {
        if (maxWidth >= TWO_PANE_MIN_WIDTH) {
            Row(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
                Column(
                    Modifier.weight(1f).fillMaxHeight().padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Hero(player, focusRunning, onFocus, Modifier.weight(1f, fill = false))
                }
                Column(
                    Modifier.weight(1.1f).fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 24.dp, top = 72.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(28.dp)
                ) {
                    Details(player, mostOpened, onManageDelays)
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(top = 24.dp, bottom = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Hero(player, focusRunning, onFocus, Modifier.widthIn(max = 340.dp))
                Spacer(Modifier.height(36.dp))
                Column(verticalArrangement = Arrangement.spacedBy(28.dp)) {
                    Details(player, mostOpened, onManageDelays)
                }
            }
        }

        IconButton(onClick = onClose, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)) {
            Icon(
                Icons.Default.Close,
                contentDescription = stringResource(R.string.content_description_close),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ColumnScope.Hero(
    player: PlayerState,
    focusRunning: Boolean,
    onFocus: () -> Unit,
    mascotModifier: Modifier
) {
    val rank = stringResource(player.rank.label)
    val description = stringResource(
        R.string.command_center_core_description,
        rank, player.level, (player.levelProgress * 100).toInt()
    )
    Mascot(
        mood = if (player.missionsCompleted > 0) MascotMood.HAPPY else MascotMood.IDLE,
        modifier = mascotModifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .semantics { contentDescription = description },
        rank = player.rank,
        interactive = true
    )
    Text(
        rank,
        style = MaterialTheme.typography.displaySmall,
        fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(Modifier.height(2.dp))
    Text(
        stringResource(R.string.command_center_level, player.level) + "  ·  " +
                stringResource(
                    R.string.command_center_xp, player.xpIntoLevel, player.xpForNextLevel
                ),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(10.dp))
    ProgressBar(player.levelProgress, Modifier.widthIn(max = 260.dp))
    Spacer(Modifier.height(10.dp))
    Text(
        if (player.streak > 0) {
            pluralStringResource(R.plurals.command_center_streak, player.streak, player.streak)
        } else {
            stringResource(R.string.command_center_streak_none)
        },
        color = if (player.streak > 0) {
            MaterialTheme.colorScheme.tertiary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    )
    Spacer(Modifier.height(24.dp))
    TactileButton(onClick = onFocus, modifier = Modifier.fillMaxWidth()) {
        Text(
            stringResource(
                if (focusRunning) {
                    R.string.command_center_continue_focus
                } else {
                    R.string.command_center_start_focus
                }
            )
        )
    }
}

@Composable
private fun Details(
    player: PlayerState,
    mostOpened: List<Pair<String, Int>>,
    onManageDelays: () -> Unit
) {
    Section(stringResource(R.string.command_center_missions)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            player.missions.forEach { MissionCard(it) }
        }
    }

    Section(stringResource(R.string.command_center_today)) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Stat(player.todayMinutes, stringResource(R.string.command_center_focus_minutes))
            Stat(player.todayResisted, stringResource(R.string.command_center_resisted))
            Stat(player.todayOpens, stringResource(R.string.command_center_opens))
        }
    }

    Section(stringResource(R.string.command_center_week)) {
        WeekChart(player.week)
    }

    if (mostOpened.isNotEmpty()) {
        Section(stringResource(R.string.command_center_most_opened)) {
            Column(
                Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onManageDelays)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            ) {
                mostOpened.forEach { (label, opens) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                        Text(
                            label,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            pluralStringResource(R.plurals.command_center_open_count, opens, opens),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    stringResource(R.string.command_center_most_opened_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            }
        }
    }

    Section(stringResource(R.string.command_center_badges)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            player.badges.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { BadgeCard(it, Modifier.weight(1f)) }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        content()
    }
}

/** Turns over when the mission gets completed while it is on screen. */
@Composable
private fun MissionCard(progress: MissionProgress) {
    val colors = MaterialTheme.colorScheme
    val fraction by animateFloatAsState(
        (progress.current / progress.mission.target.toFloat()).coerceIn(0f, 1f),
        tween(900), label = "mission"
    )
    val flip = remember { Animatable(0f) }
    var wasCompleted by remember { mutableStateOf(progress.completed) }
    LaunchedEffect(progress.completed) {
        val justCompleted = progress.completed && !wasCompleted
        wasCompleted = progress.completed
        if (justCompleted) {
            flip.snapTo(-180f)
            flip.animateTo(0f, tween(700, easing = FastOutSlowInEasing))
        }
    }

    Row(
        Modifier
            .fillMaxWidth()
            .graphicsLayer {
                rotationX = flip.value
                cameraDistance = 16f
                // the back of the card is empty
                alpha = if (flip.value < -90f) 0f else 1f
            }
            .tiltOnPress()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .drawBehind {
                drawRect(
                    colors.tertiaryContainer,
                    size = Size(size.width * fraction, size.height)
                )
            }
            .heightIn(min = 64.dp)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(progress.mission.label(), color = colors.onSurface)
            Text(
                stringResource(
                    R.string.command_center_badge_progress,
                    progress.current.coerceAtMost(progress.mission.target), progress.mission.target
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        }
        Spacer(Modifier.size(12.dp))
        if (progress.completed) {
            Icon(
                Icons.Default.Check,
                contentDescription = stringResource(R.string.command_center_badge_unlocked),
                tint = colors.onTertiary,
                modifier = Modifier.background(colors.tertiary, CircleShape).padding(5.dp).size(18.dp)
            )
        } else {
            Text(
                stringResource(R.string.command_center_reward, progress.mission.reward),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RowScope.Stat(value: Int, label: String) {
    Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
        Text(
            value.toString(),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Every bar is labelled with its value, so there is no need for an axis. */
@Composable
private fun WeekChart(week: List<DayFocus>) {
    val colors = MaterialTheme.colorScheme
    val goal = Progression.DAILY_GOAL_MINUTES
    val max = (week.maxOfOrNull { it.minutes } ?: 0).coerceAtLeast(goal * 2)
    val dash = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 8f)) }

    Column {
        Row(
            Modifier.fillMaxWidth().height(CHART_HEIGHT).drawBehind {
                val y = size.height * (1 - goal / max.toFloat())
                drawLine(
                    colors.outline, Offset(0f, y), Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(), pathEffect = dash
                )
            }
        ) {
            week.forEach { day ->
                val fraction by animateFloatAsState(
                    day.minutes / max.toFloat(), tween(800), label = "day"
                )
                Box(
                    Modifier.weight(1f).fillMaxHeight().drawBehind {
                        val barWidth = 18.dp.toPx()
                        val barHeight = size.height * fraction
                        val radius = 4.dp.toPx().coerceAtMost(barHeight)
                        // the lower corners are clipped away, bars stand on the baseline
                        clipRect(bottom = size.height) {
                            drawRoundRect(
                                colors.primary,
                                topLeft = Offset((size.width - barWidth) / 2, size.height - barHeight),
                                size = Size(barWidth, barHeight + radius),
                                cornerRadius = CornerRadius(radius)
                            )
                        }
                    }
                )
            }
        }
        HorizontalDivider(color = colors.outlineVariant)
        Row(Modifier.padding(top = 8.dp)) {
            week.forEach { day ->
                val date = LocalDate.ofEpochDay(day.epochDay)
                val minutes = pluralStringResource(
                    R.plurals.command_center_minutes, day.minutes, day.minutes
                )
                val description =
                    "${date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())}: $minutes"
                Column(
                    Modifier.weight(1f).semantics(mergeDescendants = true) {
                        contentDescription = description
                    },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        day.minutes.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onBackground
                    )
                }
            }
        }
        Text(
            stringResource(R.string.command_center_week_goal, goal),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(top = 10.dp)
        )
    }
}

private val CHART_HEIGHT = 120.dp

@Composable
private fun BadgeCard(progress: BadgeProgress, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier
            .tiltOnPress()
            .clip(RoundedCornerShape(20.dp))
            .background(if (progress.unlocked) colors.tertiaryContainer else colors.surface)
            .heightIn(min = 84.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            stringResource(progress.badge.label),
            color = if (progress.unlocked) colors.onSurface else colors.onSurfaceVariant,
            textAlign = TextAlign.Start
        )
        Spacer(Modifier.height(2.dp))
        Text(
            if (progress.unlocked) {
                stringResource(R.string.command_center_badge_unlocked)
            } else {
                stringResource(
                    R.string.command_center_badge_progress, progress.current, progress.badge.target
                )
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (progress.unlocked) colors.tertiary else colors.onSurfaceVariant
        )
    }
}
