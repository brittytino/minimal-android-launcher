package de.brittytino.android.launcher.data

import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import de.brittytino.android.launcher.Application
import de.brittytino.android.launcher.game.FocusSessionEntity
import de.brittytino.android.launcher.preferences.LauncherPreferences
import de.brittytino.android.launcher.preferences.PREFERENCE_VERSION
import de.brittytino.android.launcher.preferences.migratePreferencesToNewVersion
import de.brittytino.android.launcher.preferences.legacy.KEY_WALLPAPER_REPLACED
import de.brittytino.android.launcher.preferences.theme.FoxWallpaper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class BackupTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val database get() = AppDatabase.getDatabase(app)
    private val secret = "custom_password"

    /** A single test, because the application can only be started once per process. */
    @Test
    fun backup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        `brings everything back`()
        `keeps secrets out`()
        `changes nothing if the file is broken`()
        `the wallpaper of the user is back after the update`()
    }

    private fun `brings everything back`() = runBlocking {
        LauncherPreferences.scene().wallpaper(FoxWallpaper.SNOW)
        database.appLaunchDelayDao().insertOrUpdate(AppLaunchDelayEntity("com.example", 20, true))
        database.progressDao().insertSessions(listOf(FocusSessionEntity(0, 20_000, 540, 25, 25, true)))
        val backup = Backup.create(app)

        LauncherPreferences.scene().wallpaper(FoxWallpaper.PHONE)
        LauncherPreferences.mindful().planEnabled(true)
        database.appLaunchDelayDao().insertOrUpdate(AppLaunchDelayEntity("com.other", 5, true))
        Backup.restore(app, backup)

        assertEquals(FoxWallpaper.SNOW, LauncherPreferences.scene().wallpaper())
        assertFalse(LauncherPreferences.mindful().planEnabled())
        assertEquals(listOf(AppLaunchDelayEntity("com.example", 20, true)), database.appLaunchDelayDao().getAll())
        assertEquals(25, database.progressDao().getSessions().single().focusedMinutes)
        assertTrue(LauncherPreferences.internal().started())
    }

    private fun `keeps secrets out`() = runBlocking {
        val preferences = LauncherPreferences.getSharedPreferences()
        preferences.edit { putString(secret, "hunter22") }
        val backup = Backup.create(app)
        assertFalse(backup.contains("hunter22"))
        // and a backup can't be used to get rid of them
        Backup.restore(app, backup)
        assertEquals("hunter22", preferences.getString(secret, null))
        preferences.edit { remove(secret) }
    }

    private fun `changes nothing if the file is broken`() = runBlocking {
        LauncherPreferences.scene().wallpaper(FoxWallpaper.AUTUMN)
        val valid = Backup.create(app)
        listOf("", "{}", "cat picture", valid.dropLast(20), valid.replace("\"format\": 1", "\"format\": 99")).forEach {
            try {
                Backup.restore(app, it)
                throw AssertionError("accepted: ${it.take(20)}")
            } catch (_: Backup.InvalidBackupException) {
            }
        }
        assertEquals(FoxWallpaper.AUTUMN, LauncherPreferences.scene().wallpaper())
    }

    private fun `the wallpaper of the user is back after the update`() {
        LauncherPreferences.getSharedPreferences().edit {
            remove("scene.wallpaper")
            putBoolean("scene.backdrop", true)
            putLong("wallpaper_rotation_date", 20_000)
        }
        LauncherPreferences.internal().versionCode(102)
        migratePreferencesToNewVersion(app)
        assertEquals(PREFERENCE_VERSION, LauncherPreferences.internal().versionCode())
        assertEquals(FoxWallpaper.PHONE, LauncherPreferences.scene().wallpaper())
        assertFalse(LauncherPreferences.getSharedPreferences().contains("scene.backdrop"))
        assertTrue(LauncherPreferences.getSharedPreferences().getBoolean(KEY_WALLPAPER_REPLACED, false))
    }
}
