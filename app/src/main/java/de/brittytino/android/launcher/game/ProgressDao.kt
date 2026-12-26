package de.brittytino.android.launcher.game

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgressDao {
    @Query("SELECT * FROM focus_session ORDER BY epochDay, id")
    suspend fun getSessions(): List<FocusSessionEntity>

    @Query("SELECT * FROM app_activity ORDER BY epochDay, packageName")
    suspend fun getActivities(): List<AppActivityEntity>

    @Query("DELETE FROM focus_session")
    suspend fun deleteSessions()

    @Query("DELETE FROM app_activity")
    suspend fun deleteActivities()

    @Insert
    suspend fun insertSessions(sessions: List<FocusSessionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivities(activities: List<AppActivityEntity>)
    @Insert
    suspend fun insertSession(session: FocusSessionEntity)

    @Query("SELECT * FROM focus_session ORDER BY epochDay, id")
    fun observeSessions(): Flow<List<FocusSessionEntity>>

    @Query(
        "SELECT epochDay, SUM(opens) AS opens, SUM(resisted) AS resisted " +
                "FROM app_activity GROUP BY epochDay ORDER BY epochDay"
    )
    fun observeDays(): Flow<List<DayActivity>>

    @Query(
        "SELECT * FROM app_activity WHERE epochDay = :epochDay AND opens > 0 " +
                "ORDER BY opens DESC, packageName LIMIT :limit"
    )
    fun observeMostOpened(epochDay: Long, limit: Int): Flow<List<AppActivityEntity>>

    @Query("SELECT opens FROM app_activity WHERE epochDay = :epochDay AND packageName = :packageName")
    suspend fun getOpens(epochDay: Long, packageName: String): Int?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfMissing(activity: AppActivityEntity)

    @Query(
        "UPDATE app_activity SET opens = opens + :opens, resisted = resisted + :resisted " +
                "WHERE epochDay = :epochDay AND packageName = :packageName"
    )
    suspend fun increment(epochDay: Long, packageName: String, opens: Int, resisted: Int)

    @Transaction
    suspend fun record(epochDay: Long, packageName: String, opens: Int = 0, resisted: Int = 0) {
        insertIfMissing(AppActivityEntity(epochDay, packageName))
        increment(epochDay, packageName, opens, resisted)
    }
}
