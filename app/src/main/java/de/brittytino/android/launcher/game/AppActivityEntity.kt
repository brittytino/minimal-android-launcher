package de.brittytino.android.launcher.game

import androidx.room.Entity

/**
 * How often an app was opened through the launcher on a given day,
 * and how often the user decided against opening it.
 */
@Entity(tableName = "app_activity", primaryKeys = ["epochDay", "packageName"])
data class AppActivityEntity(
    val epochDay: Long,
    val packageName: String,
    val opens: Int = 0,
    val resisted: Int = 0
)

/** Sum of all [AppActivityEntity] rows of one day. */
data class DayActivity(
    val epochDay: Long,
    val opens: Int,
    val resisted: Int
)
