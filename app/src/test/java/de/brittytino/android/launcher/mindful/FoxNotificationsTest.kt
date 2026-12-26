package de.brittytino.android.launcher.mindful

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.test.core.app.ApplicationProvider
import de.brittytino.android.launcher.Application
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.data.FocusModeRepository.FocusState
import de.brittytino.android.launcher.sendTimeUpNotification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class FoxNotificationsTest {
    private val app: Application = ApplicationProvider.getApplicationContext()
    private val manager = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private val notifications = shadowOf(manager)

    private fun receive(action: String) =
        FoxNotesReceiver().onReceive(app, Intent(app, FoxNotesReceiver::class.java).setAction(action))

    @Test
    fun `the fox writes`() {
        // a single test, because the application can only be started once per process
        completedSession()
        manager.cancelAll()
        timeUp()
    }

    private fun completedSession() {
        val controller = app.focusController
        controller.start(25)
        receive(FoxNotes.ACTION_SESSION)
        assertEquals("too early", 0, notifications.size())

        controller.repository.sessionStartedAt -= 25 * 60_000L
        receive(FoxNotes.ACTION_SESSION)
        assertEquals(FocusState.INACTIVE, controller.repository.focusState)
        assertEquals(1, notifications.size())

        receive(FoxNotes.ACTION_SESSION)
        assertEquals("only once", 1, notifications.size())
    }

    private fun timeUp() {
        sendTimeUpNotification(app, "com.example", 5)
        val notification = notifications.allNotifications.single()
        assertEquals(R.drawable.ic_fox, notification.smallIcon.resId)
        val icon = notification.getLargeIcon()
        assertNotNull(icon)
        val bitmap = (icon.loadDrawable(app) as BitmapDrawable).bitmap
        assertTrue(bitmap.width > 0)
        File("build/outputs/screens/notification_icon.png").also { it.parentFile?.mkdirs() }
            .outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
