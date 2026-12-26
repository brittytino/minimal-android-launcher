package de.brittytino.android.launcher

import de.brittytino.android.launcher.ui.hub.CommandCenterActivity
import de.brittytino.android.launcher.mindful.EveningNote
import de.brittytino.android.launcher.game.PlayerState
import androidx.core.graphics.createBitmap
import androidx.core.content.ContextCompat
import androidx.annotation.DrawableRes
import android.graphics.Rect
import android.graphics.Path
import android.graphics.Paint
import android.graphics.Canvas
import android.graphics.BitmapFactory
import android.graphics.Bitmap
import android.app.Notification
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import de.brittytino.android.launcher.mindful.TimeUpActivity
import de.brittytino.android.launcher.ui.EXTRA_CRASH_LOG
import de.brittytino.android.launcher.ui.ReportCrashActivity
import java.io.PrintWriter
import java.io.StringWriter
import kotlin.random.Random

private val NOTIFICATION_CHANNEL_CRASH = "launcher:crash"
private const val NOTIFICATION_CHANNEL_TIME_UP = "launcher:time_up"
private const val NOTIFICATION_CHANNEL_FOX = "launcher:fox"
private const val NOTIFICATION_ID_TIME_UP = 1
private const val NOTIFICATION_ID_SESSION = 2
private const val NOTIFICATION_ID_EVENING = 3

fun createNotificationChannels(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val notificationChannel = NotificationChannel(
            NOTIFICATION_CHANNEL_CRASH,
            context.getString(R.string.notification_channel_crash),
            NotificationManager.IMPORTANCE_HIGH
        )

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(notificationChannel)
        notificationManager.createNotificationChannel(
            NotificationChannel(
                NOTIFICATION_CHANNEL_TIME_UP,
                context.getString(R.string.notification_channel_time_up),
                NotificationManager.IMPORTANCE_HIGH
            )
        )
        notificationManager.createNotificationChannel(
            NotificationChannel(
                NOTIFICATION_CHANNEL_FOX,
                context.getString(R.string.notification_channel_fox),
                // silent
                NotificationManager.IMPORTANCE_LOW
            ).also { it.setShowBadge(false) }
        )
    }
}

fun requestNotificationPermission(activity: Activity) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        return
    }

    val permission =
        (activity.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)

    if (!permission) {
        ActivityCompat.requestPermissions(
            activity,
            arrayOf( android.Manifest.permission.POST_NOTIFICATIONS ),
            1
        )
    }
}

/** All notifications come from the fox. */
private fun foxNotification(
    context: Context, channel: String, title: String, text: String, @DrawableRes pose: Int
) = NotificationCompat.Builder(context, channel)
    .setSmallIcon(R.drawable.ic_fox)
    .setColor(ContextCompat.getColor(context, R.color.fox_fur))
    .setLargeIcon(portrait(context, pose))
    .setContentTitle(title)
    .setContentText(text)
    .setStyle(NotificationCompat.BigTextStyle().bigText(text))

/** The head of the companion. */
private fun portrait(context: Context, @DrawableRes pose: Int): Bitmap? {
    val picture = BitmapFactory.decodeResource(
        context.resources, pose, BitmapFactory.Options().also { it.inScaled = false }
    ) ?: return null
    val size = picture.width * 6 / 10
    val left = (picture.width - size) * 2 / 5
    val top = picture.height / 14
    val portrait = createBitmap(PORTRAIT_SIZE, PORTRAIT_SIZE)
    Canvas(portrait).apply {
        drawCircle(
            PORTRAIT_SIZE / 2f, PORTRAIT_SIZE / 2f, PORTRAIT_SIZE / 2f,
            Paint(Paint.ANTI_ALIAS_FLAG).also {
                it.color = ContextCompat.getColor(context, R.color.fox_cream)
            }
        )
        val clip = Path().also {
            it.addCircle(PORTRAIT_SIZE / 2f, PORTRAIT_SIZE / 2f, PORTRAIT_SIZE / 2f, Path.Direction.CW)
        }
        clipPath(clip)
        drawBitmap(
            picture, Rect(left, top, left + size, top + size),
            Rect(0, 0, PORTRAIT_SIZE, PORTRAIT_SIZE), Paint(Paint.FILTER_BITMAP_FLAG)
        )
    }
    return portrait
}

private fun notify(context: Context, id: Int, notification: Notification) {
    try {
        NotificationManagerCompat.from(context).notify(id, notification)
    } catch (e: SecurityException) {
        Log.w("Launcher", "Not allowed to send notifications", e)
    }
}

private fun openCommandCenter(context: Context, id: Int) = PendingIntent.getActivity(
    context, id,
    Intent(context, CommandCenterActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
)

/** A focus session was completed while the phone was away. */
fun sendSessionDoneNotification(context: Context, minutes: Int) = notify(
    context, NOTIFICATION_ID_SESSION,
    foxNotification(
        context, NOTIFICATION_CHANNEL_FOX,
        context.getString(R.string.note_session_title),
        context.resources.getQuantityString(R.plurals.note_session_text, minutes, minutes),
        R.drawable.mascot_wave
    ).setContentIntent(openCommandCenter(context, NOTIFICATION_ID_SESSION))
        .setAutoCancel(true)
        .build()
)

/** The focus time which was planned has started. */
fun sendPlanStartedNotification(context: Context, minutes: Int) = notify(
    context, NOTIFICATION_ID_SESSION,
    foxNotification(
        context, NOTIFICATION_CHANNEL_FOX,
        context.getString(R.string.note_plan_title),
        context.resources.getQuantityString(R.plurals.note_plan_text, minutes, minutes),
        R.drawable.mascot_calm
    ).setContentIntent(openCommandCenter(context, NOTIFICATION_ID_SESSION))
        .setAutoCancel(true)
        .setTimeoutAfter(minutes * 60_000L)
        .build()
)

fun sendEveningNotification(context: Context, player: PlayerState) {
    val note = EveningNote.choose(player)
    notify(
        context, NOTIFICATION_ID_EVENING,
        foxNotification(
            context, NOTIFICATION_CHANNEL_FOX,
            context.getString(note.title), context.getString(note.text, note.number(player)),
            if (note == EveningNote.TOMORROW) R.drawable.mascot_asleep else R.drawable.mascot_calm
        ).setContentIntent(openCommandCenter(context, NOTIFICATION_ID_EVENING))
            .setAutoCancel(true)
            // it is about today, and gone when the day is over
            .setTimeoutAfter(NOTE_LIFETIME_MS)
            .build()
    )
}

private const val PORTRAIT_SIZE = 256
private const val NOTE_LIFETIME_MS = 4 * 60 * 60_000L

fun sendCrashNotification(context: Context, throwable: Throwable) {
    val stringWriter = StringWriter()
    val printWriter = PrintWriter(stringWriter)
    throwable.printStackTrace(printWriter)

    val intent = Intent(context, ReportCrashActivity::class.java)
    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
    intent.putExtra(EXTRA_CRASH_LOG, stringWriter.toString())

    val pendingIntent = PendingIntent.getActivity(
        context,
        Random.nextInt(),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    notify(
        context, 0,
        foxNotification(
            context, NOTIFICATION_CHANNEL_CRASH,
            context.getString(R.string.notification_crash_title),
            context.getString(R.string.notification_crash_explanation),
            R.drawable.mascot_worried
        ).setContentIntent(pendingIntent)
            .setAutoCancel(false)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
    )
}

/**
 * Tells the user that the time they allotted for an app is over.
 * Only used if the accessibility service, which can show [TimeUpActivity] directly, is disabled.
 */
fun sendTimeUpNotification(context: Context, packageName: String, minutes: Int) {
    val pendingIntent = PendingIntent.getActivity(
        context,
        NOTIFICATION_ID_TIME_UP,
        TimeUpActivity.createIntent(context, packageName, minutes),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    notify(
        context, NOTIFICATION_ID_TIME_UP,
        foxNotification(
            context, NOTIFICATION_CHANNEL_TIME_UP,
            context.getString(R.string.time_up_title),
            context.resources.getQuantityString(R.plurals.time_up_message, minutes, minutes),
            R.drawable.mascot_worried
        ).setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
    )
}
