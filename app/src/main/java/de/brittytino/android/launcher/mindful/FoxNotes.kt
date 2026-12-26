package de.brittytino.android.launcher.mindful

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import de.brittytino.android.launcher.Application
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.data.FocusModeRepository.FocusState
import de.brittytino.android.launcher.data.FocusSessionController
import de.brittytino.android.launcher.game.PlayerState
import de.brittytino.android.launcher.preferences.LauncherPreferences
import de.brittytino.android.launcher.sendEveningNotification
import de.brittytino.android.launcher.sendSessionDoneNotification
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalTime
import java.time.ZonedDateTime

/** What the fox writes in the evening. */
enum class EveningNote(val title: Int, val text: Int) {
    TOGETHER(R.string.note_together_title, R.string.note_together_text),
    STRONG(R.string.note_strong_title, R.string.note_strong_text),
    TOMORROW(R.string.note_tomorrow_title, R.string.note_tomorrow_text);

    /** The number which is mentioned in the text. */
    fun number(player: PlayerState) = when (this) {
        TOGETHER -> player.todayMinutes
        STRONG -> player.todayResisted
        TOMORROW -> 0
    }

    companion object {
        /** A day without focus time is not a failure, so there is no note which says so. */
        fun choose(player: PlayerState) = when {
            player.todayMinutes > 0 -> TOGETHER
            player.todayResisted > 0 -> STRONG
            else -> TOMORROW
        }
    }
}

/**
 * The fox writes at two occasions: when a focus session is complete, and once in the evening.
 *
 * Its notes are warm, but silent, and there are no others: a launcher against distraction must not
 * become one. For the same reason they never ask to open the app.
 */
object FoxNotes {
    private const val WINDOW_MS = 10_000L
    private const val EVENING_WINDOW_MS = 20 * 60_000L
    private val EVENING: LocalTime = LocalTime.of(20, 30)

    const val ACTION_SESSION = "de.brittytino.android.launcher.SESSION_DONE"
    const val ACTION_EVENING = "de.brittytino.android.launcher.EVENING_NOTE"

    /** Has to be called whenever the state of the focus session has changed. */
    fun scheduleSessionEnd(context: Context, controller: FocusSessionController) {
        val alarm = pendingIntent(context, ACTION_SESSION)
        val remaining = controller.remainingMillis()
        if (remaining == null) {
            alarmManager(context).cancel(alarm)
            return
        }
        val paused = controller.repository.focusState == FocusState.PAUSED
        val delay = remaining + if (paused) controller.pauseRemainingMillis() else 0
        alarmManager(context).setWindow(
            AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + delay, WINDOW_MS, alarm
        )
    }

    fun scheduleEvening(context: Context) {
        val alarm = pendingIntent(context, ACTION_EVENING)
        if (!LauncherPreferences.mindful().eveningNote()) {
            alarmManager(context).cancel(alarm)
            return
        }
        // doesn't wake up the device
        alarmManager(context).setWindow(
            AlarmManager.RTC, nextEvening(ZonedDateTime.now()).toInstant().toEpochMilli(),
            EVENING_WINDOW_MS, alarm
        )
    }

    internal fun nextEvening(now: ZonedDateTime): ZonedDateTime {
        val today = now.with(EVENING)
        return if (today.isAfter(now)) today else today.plusDays(1)
    }

    private fun pendingIntent(context: Context, action: String) = PendingIntent.getBroadcast(
        context, 0, Intent(context, FoxNotesReceiver::class.java).setAction(action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun alarmManager(context: Context) =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
}

class FoxNotesReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? Application ?: return
        when (intent.action) {
            FoxNotes.ACTION_SESSION -> onSessionEnd(app)
            FoxNotes.ACTION_EVENING -> onEvening(app)
        }
    }

    private fun onSessionEnd(app: Application) {
        val controller = app.focusController
        val minutes = controller.repository.sessionPlannedMinutes
        if (controller.repository.focusState == FocusState.INACTIVE) return
        controller.tick()
        if (controller.repository.focusState == FocusState.INACTIVE) {
            sendSessionDoneNotification(app, minutes)
        } else {
            // the pause was shorter or longer than expected
            FoxNotes.scheduleSessionEnd(app, controller)
        }
    }

    private fun onEvening(app: Application) {
        FoxNotes.scheduleEvening(app)
        // Whoever is focused at the moment doesn't want to be disturbed.
        if (!LauncherPreferences.mindful().eveningNote() || app.focusController.repository.isFocusActive) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                withTimeoutOrNull(TIMEOUT_MS) { app.progressRepository.player.first() }
                    ?.let { sendEveningNotification(app, it) }
            } catch (e: RuntimeException) {
                Log.w("FoxNotes", "Unable to write the evening note", e)
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        const val TIMEOUT_MS = 8_000L
    }
}
