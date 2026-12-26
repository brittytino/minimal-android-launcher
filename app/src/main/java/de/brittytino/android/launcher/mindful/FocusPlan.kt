package de.brittytino.android.launcher.mindful

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import de.brittytino.android.launcher.Application
import de.brittytino.android.launcher.data.FocusModeRepository.FocusState
import de.brittytino.android.launcher.preferences.LauncherPreferences
import de.brittytino.android.launcher.sendPlanStartedNotification
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId

/** Focus time which starts by itself. It may end after midnight. */
data class FocusPlan(val days: Set<DayOfWeek>, val startMinute: Int, val minutes: Int) {

    private fun startOn(day: LocalDateTime) =
        day.toLocalDate().atStartOfDay().plusMinutes(startMinute.toLong())

    /** @return when the focus time which is running at the moment has started */
    fun currentStart(now: LocalDateTime): LocalDateTime? =
        listOf(now, now.minusDays(1)).map(::startOn).firstOrNull {
            it.dayOfWeek in days && !it.isAfter(now) && it.plusMinutes(minutes.toLong()).isAfter(now)
        }

    fun nextStart(now: LocalDateTime): LocalDateTime? =
        (0L..7L).map { startOn(now.plusDays(it)) }.firstOrNull { it.dayOfWeek in days && it.isAfter(now) }

    companion object {
        /** Nobody benefits from the last few minutes. */
        private const val MIN_MINUTES = 5

        fun load() = LauncherPreferences.mindful().let { FocusPlan(toDays(it.planDays()), it.planStart(), it.planMinutes()) }

        fun toDays(mask: Int) = DayOfWeek.entries.filter { mask and (1 shl it.ordinal) != 0 }.toSet()
        fun toMask(days: Set<DayOfWeek>) = days.sumOf { 1 shl it.ordinal }

        /** Has to be called when the plan has changed and when the launcher is started. */
        fun schedule(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val alarm = PendingIntent.getBroadcast(
                context, 0, Intent(context, FocusPlanReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val next = if (LauncherPreferences.mindful().planEnabled()) {
                load().nextStart(LocalDateTime.now())
            } else null
            if (next == null) {
                alarmManager.cancel(alarm)
                return
            }
            alarmManager.setWindow(
                AlarmManager.RTC_WAKEUP,
                next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), WINDOW_MS, alarm
            )
        }

        /** A plan which is changed or turned on applies from the next time, not immediately. */
        fun skipCurrent() {
            load().currentStart(LocalDateTime.now())?.let { markHandled(it) }
        }

        /**
         * Starts the planned focus time, if it is time for it. The alarm may be late or missing, so
         * this is also called when the user returns to the home screen.
         *
         * @return the duration in minutes if a session was started
         */
        fun startIfDue(app: Application, now: LocalDateTime = LocalDateTime.now()): Int? {
            if (!LauncherPreferences.mindful().planEnabled()) return null
            val plan = load()
            val start = plan.currentStart(now) ?: return null
            // Whoever ended the session early doesn't want it to start again.
            if (LauncherPreferences.mindful().planHandled() == start.toString()) return null
            markHandled(start)
            val remaining = plan.minutes - Duration.between(start, now).toMinutes().toInt()
            val controller = app.focusController
            if (remaining < MIN_MINUTES || controller.repository.focusState != FocusState.INACTIVE) return null
            controller.repository.prepareSession()
            controller.start(remaining)
            return remaining
        }

        private fun markHandled(start: LocalDateTime) =
            LauncherPreferences.mindful().planHandled(start.toString())

        private const val WINDOW_MS = 60_000L
    }
}

class FocusPlanReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? Application ?: return
        FocusPlan.startIfDue(app)?.let {
            Log.i("FocusPlan", "started")
            sendPlanStartedNotification(app, it)
        }
        FocusPlan.schedule(app)
    }
}
