package de.brittytino.android.launcher.game

import kotlin.math.min

enum class Rank(val minLevel: Int) {
    DRIFTER(1),
    SCOUT(3),
    NAVIGATOR(6),
    COMMANDER(10),
    SENTINEL(15),
    LUMINARY(25);

    companion object {
        fun forLevel(level: Int): Rank = entries.last { level >= it.minLevel }
    }
}

enum class MissionType { FOCUS_MINUTES, COMPLETE_SESSIONS, EARLY_START, DEEP_SESSION, RESIST }

data class Mission(val type: MissionType, val target: Int, val reward: Int)

data class MissionProgress(val mission: Mission, val current: Int) {
    val completed: Boolean get() = current >= mission.target
}

enum class Badge(val target: Int) {
    FIRST_SESSION(1),
    STREAK_WEEK(7),
    DEEP_TEN_HOURS(600),
    RESIST_FIFTY(50),
    STREAK_MONTH(30),
    DEEP_HUNDRED_HOURS(6000)
}

data class BadgeProgress(val badge: Badge, val current: Int) {
    val unlocked: Boolean get() = current >= badge.target
}

data class DayFocus(val epochDay: Long, val minutes: Int)

data class PlayerState(
    val totalXp: Int = 0,
    val level: Int = 1,
    val xpIntoLevel: Int = 0,
    val xpForNextLevel: Int = Progression.xpToAdvance(1),
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val todayMinutes: Int = 0,
    val todayOpens: Int = 0,
    val todayResisted: Int = 0,
    val missions: List<MissionProgress> = emptyList(),
    val week: List<DayFocus> = emptyList(),
    val badges: List<BadgeProgress> = emptyList()
) {
    val rank: Rank get() = Rank.forLevel(level)
    val levelProgress: Float get() = xpIntoLevel / xpForNextLevel.toFloat()
    val missionsCompleted: Int get() = missions.count { it.completed }
}

/**
 * The rules of the game.
 *
 * Progress is a pure function of the activity log, nothing is ever "awarded" and stored.
 * That makes double rewards impossible and keeps the rules testable.
 *
 * XP is earned exclusively by *not* using the phone. There must never be a reward for opening
 * the launcher, tapping something or checking in: that would turn this into yet another slot machine.
 */
object Progression {
    /** Focus minutes required for a day to count towards the streak. */
    const val DAILY_GOAL_MINUTES = 25
    const val XP_PER_RESIST = 10

    /** Resisting is only rewarded this often per day, so it can't be farmed. */
    const val MAX_REWARDED_RESISTS = 10

    /** An open-ended session that was forgotten overnight should not be worth ten levels. */
    const val MAX_REWARDED_SESSION_MINUTES = 480
    private const val EARLY_START_BEFORE_MINUTE = 10 * 60
    private const val DEEP_SESSION_MINUTES = 45
    private const val DAYS_PER_WEEK = 7

    fun xpToAdvance(level: Int): Int = 100 + 50 * (level - 1)

    fun sessionXp(session: FocusSessionEntity): Int {
        val minutes = min(session.focusedMinutes, MAX_REWARDED_SESSION_MINUTES)
        return when {
            !session.completed -> minutes
            session.plannedMinutes > 0 -> minutes * 5 / 2
            else -> minutes * 2
        }
    }

    /** Missions only depend on the day, so past days can be re-evaluated at any time. */
    fun missionsFor(epochDay: Long): List<Mission> {
        fun <T> pick(vararg options: T): T = options[Math.floorMod(epochDay, options.size.toLong()).toInt()]
        return listOf(
            Mission(MissionType.FOCUS_MINUTES, pick(25, 45, 30, 60), 50),
            pick(
                Mission(MissionType.COMPLETE_SESSIONS, 2, 60),
                Mission(MissionType.EARLY_START, 1, 60),
                Mission(MissionType.DEEP_SESSION, 1, 80)
            ),
            Mission(MissionType.RESIST, pick(3, 2, 3, 4, 5), 40)
        )
    }

    fun missionProgress(
        epochDay: Long,
        sessions: List<FocusSessionEntity>,
        activity: DayActivity?
    ): List<MissionProgress> = missionsFor(epochDay).map { mission ->
        val timed = sessions.filter { it.completed && it.plannedMinutes > 0 }
        MissionProgress(
            mission,
            when (mission.type) {
                MissionType.FOCUS_MINUTES -> sessions.sumOf { it.focusedMinutes }
                MissionType.COMPLETE_SESSIONS -> timed.size
                MissionType.EARLY_START -> timed.count { it.startMinuteOfDay < EARLY_START_BEFORE_MINUTE }
                MissionType.DEEP_SESSION -> timed.count { it.focusedMinutes >= DEEP_SESSION_MINUTES }
                MissionType.RESIST -> activity?.resisted ?: 0
            }
        )
    }

    fun compute(
        today: Long,
        sessions: List<FocusSessionEntity>,
        activity: List<DayActivity>
    ): PlayerState {
        val sessionsByDay = sessions.groupBy { it.epochDay }
        val activityByDay = activity.associateBy { it.epochDay }
        val minutesByDay = sessionsByDay.mapValues { (_, s) -> s.sumOf { it.focusedMinutes } }

        val xp = sessions.sumOf(::sessionXp) +
                activity.sumOf { min(it.resisted, MAX_REWARDED_RESISTS) * XP_PER_RESIST } +
                (sessionsByDay.keys + activityByDay.keys).sumOf { day ->
                    missionProgress(day, sessionsByDay[day].orEmpty(), activityByDay[day])
                        .filter { it.completed }
                        .sumOf { it.mission.reward }
                }

        var level = 1
        var remaining = xp
        while (remaining >= xpToAdvance(level)) {
            remaining -= xpToAdvance(level)
            level++
        }

        val goalDays = minutesByDay.filterValues { it >= DAILY_GOAL_MINUTES }.keys
        val bestStreak = longestRun(goalDays)

        return PlayerState(
            totalXp = xp,
            level = level,
            xpIntoLevel = remaining,
            xpForNextLevel = xpToAdvance(level),
            streak = currentStreak(today, goalDays),
            bestStreak = bestStreak,
            todayMinutes = minutesByDay[today] ?: 0,
            todayOpens = activityByDay[today]?.opens ?: 0,
            todayResisted = activityByDay[today]?.resisted ?: 0,
            missions = missionProgress(today, sessionsByDay[today].orEmpty(), activityByDay[today]),
            week = (today - DAYS_PER_WEEK + 1..today).map { DayFocus(it, minutesByDay[it] ?: 0) },
            badges = Badge.entries.map { badge ->
                BadgeProgress(
                    badge,
                    when (badge) {
                        Badge.FIRST_SESSION -> sessions.count { it.completed }
                        Badge.STREAK_WEEK, Badge.STREAK_MONTH -> bestStreak
                        Badge.DEEP_TEN_HOURS, Badge.DEEP_HUNDRED_HOURS -> minutesByDay.values.sum()
                        Badge.RESIST_FIFTY -> activity.sumOf { it.resisted }
                    }.coerceAtMost(badge.target)
                )
            }
        )
    }

    /** Today only extends the streak, a day that isn't over yet can't break it. */
    private fun currentStreak(today: Long, goalDays: Set<Long>): Int {
        var day = if (today in goalDays) today else today - 1
        var streak = 0
        while (day in goalDays) {
            streak++
            day--
        }
        return streak
    }

    private fun longestRun(goalDays: Set<Long>): Int = goalDays
        .filter { it - 1 !in goalDays }
        .maxOfOrNull { start -> generateSequence(start) { it + 1 }.takeWhile { it in goalDays }.count() }
        ?: 0
}
