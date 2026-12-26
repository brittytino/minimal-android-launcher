package de.brittytino.android.launcher.ui.home

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.text.format.DateFormat
import androidx.annotation.ArrayRes
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.game.PlayerState
import java.time.LocalDateTime
import java.util.Date
import java.util.concurrent.TimeUnit

/** What the fox has to say. */
sealed interface FoxLine {
    data class Battery(val percent: Int) : FoxLine
    data class Alarm(val timeMillis: Long) : FoxLine
    data object MissionsDone : FoxLine

    /** One of the greetings for this time of the day. */
    data class Greeting(@param:ArrayRes val greetings: Int, val index: Int) : FoxLine
}

/**
 * Chooses the most helpful thing to say.
 *
 * The greeting stays the same for the whole day. If there was something new each time, unlocking
 * the phone would become a game of chance.
 */
object FoxTalk {
    private const val LOW_BATTERY = 15
    private const val EVENING = 20
    private val ALARM_HORIZON = TimeUnit.HOURS.toMillis(14)

    /**
     * @param batteryPercent null while charging
     * @param nextAlarm null if there is none
     */
    fun choose(
        now: LocalDateTime,
        nowMillis: Long,
        player: PlayerState,
        batteryPercent: Int?,
        nextAlarm: Long?
    ): FoxLine {
        val hour = now.hour
        return when {
            batteryPercent != null && batteryPercent <= LOW_BATTERY -> FoxLine.Battery(batteryPercent)
            (hour >= EVENING || hour < 5) && nextAlarm != null &&
                    nextAlarm - nowMillis in 0..ALARM_HORIZON -> FoxLine.Alarm(nextAlarm)

            player.missions.isNotEmpty() && player.missions.all { it.completed } -> FoxLine.MissionsDone
            else -> FoxLine.Greeting(
                when (hour) {
                    in 5..10 -> R.array.fox_morning
                    in 11..16 -> R.array.fox_day
                    in 17..21 -> R.array.fox_evening
                    else -> R.array.fox_night
                },
                now.dayOfYear
            )
        }
    }

    fun say(context: Context, player: PlayerState): String {
        val alarm = (context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager)
            ?.nextAlarmClock?.triggerTime
        val line = choose(
            LocalDateTime.now(), System.currentTimeMillis(), player, batteryPercent(context), alarm
        )
        return when (line) {
            is FoxLine.Battery -> context.getString(R.string.fox_battery, line.percent)
            is FoxLine.Alarm -> context.getString(
                R.string.fox_alarm, DateFormat.getTimeFormat(context).format(Date(line.timeMillis))
            )

            FoxLine.MissionsDone -> context.getString(R.string.fox_missions_done)
            is FoxLine.Greeting ->
                context.resources.getStringArray(line.greetings).let { it[line.index % it.size] }
        }
    }

    private fun batteryPercent(context: Context): Int? {
        // sticky, nothing is registered
        val status = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?: return null
        val level = status.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = status.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val charging = status.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        return if (charging || level < 0 || scale <= 0) null else level * 100 / scale
    }
}
