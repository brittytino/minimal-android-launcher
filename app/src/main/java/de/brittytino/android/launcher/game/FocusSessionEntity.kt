package de.brittytino.android.launcher.game

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A finished focus session. Sessions are only written once they end, so this table is an
 * append-only log from which all progress is derived (see [Progression]).
 *
 * @param epochDay local day on which the session was started
 * @param startMinuteOfDay local minute of the day (0..1439) at which the session was started
 * @param plannedMinutes planned duration, or 0 for an open-ended session
 * @param completed whether the planned duration was reached (always true for open-ended sessions)
 */
@Entity(tableName = "focus_session")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val epochDay: Long,
    val startMinuteOfDay: Int,
    val plannedMinutes: Int,
    val focusedMinutes: Int,
    val completed: Boolean
)
