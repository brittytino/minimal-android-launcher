package de.brittytino.android.launcher.ui.hub

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.game.Badge
import de.brittytino.android.launcher.game.Mission
import de.brittytino.android.launcher.game.MissionType
import de.brittytino.android.launcher.game.PlayerState
import de.brittytino.android.launcher.game.Rank
import de.brittytino.android.launcher.ui.scene3d.CoreModel

@get:StringRes
val Rank.label: Int
    get() = when (this) {
        Rank.DRIFTER -> R.string.rank_drifter
        Rank.SCOUT -> R.string.rank_scout
        Rank.NAVIGATOR -> R.string.rank_navigator
        Rank.COMMANDER -> R.string.rank_commander
        Rank.SENTINEL -> R.string.rank_sentinel
        Rank.LUMINARY -> R.string.rank_luminary
    }

@get:StringRes
val Badge.label: Int
    get() = when (this) {
        Badge.FIRST_SESSION -> R.string.badge_first_session
        Badge.STREAK_WEEK -> R.string.badge_streak_week
        Badge.STREAK_MONTH -> R.string.badge_streak_month
        Badge.DEEP_TEN_HOURS -> R.string.badge_deep_ten_hours
        Badge.DEEP_HUNDRED_HOURS -> R.string.badge_deep_hundred_hours
        Badge.RESIST_FIFTY -> R.string.badge_resist_fifty
    }

@Composable
fun Mission.label(): String = when (type) {
    MissionType.FOCUS_MINUTES -> stringResource(R.string.mission_focus_minutes, target)
    MissionType.COMPLETE_SESSIONS -> stringResource(R.string.mission_complete_sessions, target)
    MissionType.EARLY_START -> stringResource(R.string.mission_early_start)
    MissionType.DEEP_SESSION -> stringResource(R.string.mission_deep_session)
    MissionType.RESIST -> stringResource(R.string.mission_resist, target)
}

fun PlayerState.toCoreModel() = CoreModel(rank, levelProgress, missions.map { it.completed })
