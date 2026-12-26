package de.brittytino.android.launcher.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import de.brittytino.android.launcher.game.AppActivityEntity
import de.brittytino.android.launcher.game.FocusSessionEntity
import de.brittytino.android.launcher.game.ProgressDao
import de.brittytino.android.launcher.leetcode.data.LeetCodeDao
import de.brittytino.android.launcher.leetcode.data.LeetCodeUserEntity

import de.brittytino.android.launcher.leetcode.data.DailyProblemEntity

@Database(
    entities = [
        AppLaunchDelayEntity::class,
        LeetCodeUserEntity::class,
        DailyProblemEntity::class,
        FocusSessionEntity::class,
        AppActivityEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appLaunchDelayDao(): AppLaunchDelayDao
    abstract fun leetCodeDao(): LeetCodeDao
    abstract fun progressDao(): ProgressDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /** Adds the tables for focus sessions and app activity, existing data is left untouched. */
        internal val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `focus_session` (" +
                            "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "`epochDay` INTEGER NOT NULL, `startMinuteOfDay` INTEGER NOT NULL, " +
                            "`plannedMinutes` INTEGER NOT NULL, `focusedMinutes` INTEGER NOT NULL, " +
                            "`completed` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `app_activity` (" +
                            "`epochDay` INTEGER NOT NULL, `packageName` TEXT NOT NULL, " +
                            "`opens` INTEGER NOT NULL, `resisted` INTEGER NOT NULL, " +
                            "PRIMARY KEY(`epochDay`, `packageName`))"
                )
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "launcher_database"
                )
                .addMigrations(MIGRATION_3_4)
                // versions 1 and 2 never had migrations
                .fallbackToDestructiveMigrationFrom(true, 1, 2)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
