package de.brittytino.android.launcher.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import de.brittytino.android.launcher.game.FocusSessionEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppDatabaseMigrationTest {

    /** Room verifies the resulting schema on its own when the database is opened. */
    @Test
    fun `launch delays survive the migration from version 3`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = context.getDatabasePath("launcher_database").also { it.parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL("CREATE TABLE `app_launch_delay` (`packageName` TEXT NOT NULL, `delaySeconds` INTEGER NOT NULL, `enabled` INTEGER NOT NULL, PRIMARY KEY(`packageName`))")
            db.execSQL("CREATE TABLE `leetcode_users` (`username` TEXT NOT NULL, `realName` TEXT, `avatarUrl` TEXT, `totalSolved` INTEGER NOT NULL, `easySolved` INTEGER NOT NULL, `mediumSolved` INTEGER NOT NULL, `hardSolved` INTEGER NOT NULL, `ranking` INTEGER NOT NULL, `submissionCalendarJson` TEXT NOT NULL, `isMe` INTEGER NOT NULL, `lastUpdated` INTEGER NOT NULL, PRIMARY KEY(`username`))")
            db.execSQL("CREATE TABLE `daily_problems` (`date` TEXT NOT NULL, `title` TEXT NOT NULL, `difficulty` TEXT NOT NULL, `titleSlug` TEXT NOT NULL, `frontendId` TEXT NOT NULL, `link` TEXT, PRIMARY KEY(`date`))")
            db.execSQL("INSERT INTO app_launch_delay VALUES ('com.example.feed', 20, 1)")
            db.version = 3
        }

        val database = AppDatabase.getDatabase(context)
        assertEquals(20, database.appLaunchDelayDao().getDelayForApp("com.example.feed")?.delaySeconds)

        val session = FocusSessionEntity(
            epochDay = 1, startMinuteOfDay = 2, plannedMinutes = 25, focusedMinutes = 25, completed = true
        )
        database.progressDao().insertSession(session)
        assertEquals(25, database.progressDao().observeSessions().first().single().focusedMinutes)

        database.progressDao().record(5, "com.example.feed", opens = 1)
        database.progressDao().record(5, "com.example.feed", opens = 1)
        database.progressDao().record(5, "com.example.feed", resisted = 1)
        assertEquals(2, database.progressDao().getOpens(5, "com.example.feed"))
        assertEquals(1, database.progressDao().observeDays().first().single().resisted)
    }
}
