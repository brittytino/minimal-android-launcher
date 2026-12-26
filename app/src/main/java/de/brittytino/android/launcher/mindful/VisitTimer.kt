package de.brittytino.android.launcher.mindful

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import de.brittytino.android.launcher.actions.lock.LauncherAccessibilityService
import de.brittytino.android.launcher.sendTimeUpNotification

/**
 * Reminds the user when the time they allotted for an app is over.
 *
 * There is at most one timer. It is cancelled as soon as the user returns to the home screen,
 * so it only ever fires for someone who is still inside the app.
 */
object VisitTimer {
    private const val MINUTE_MS = 60_000L
    private const val WINDOW_MS = 10_000L

    fun start(context: Context, packageName: String, minutes: Int) {
        val pendingIntent = PendingIntent.getBroadcast(
            context, 0,
            Intent(context, VisitTimerReceiver::class.java)
                .putExtra(TimeUpActivity.EXTRA_PACKAGE_NAME, packageName)
                .putExtra(TimeUpActivity.EXTRA_MINUTES, minutes),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        // Exact alarms require a special permission, a few seconds more or less don't matter here.
        alarmManager(context).setWindow(
            AlarmManager.RTC_WAKEUP,
            System.currentTimeMillis() + minutes * MINUTE_MS,
            WINDOW_MS,
            pendingIntent
        )
    }

    fun cancel(context: Context) {
        val pendingIntent = PendingIntent.getBroadcast(
            context, 0,
            Intent(context, VisitTimerReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager(context).cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun alarmManager(context: Context) =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
}

class VisitTimerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val packageName = intent.getStringExtra(TimeUpActivity.EXTRA_PACKAGE_NAME) ?: return
        val minutes = intent.getIntExtra(TimeUpActivity.EXTRA_MINUTES, 0)

        if (LauncherAccessibilityService.isEnabled(context)) {
            // The service knows which app is in the foreground and may start activities.
            LauncherAccessibilityService.onVisitTimeUp(packageName, minutes)
        } else {
            sendTimeUpNotification(context, packageName, minutes)
        }
    }
}
