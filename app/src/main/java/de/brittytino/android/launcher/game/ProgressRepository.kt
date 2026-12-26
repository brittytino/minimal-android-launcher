package de.brittytino.android.launcher.game

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Access to the activity log. Everything stays on the device.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ProgressRepository(
    private val dao: ProgressDao,
    private val scope: CoroutineScope,
    private val today: () -> Long = { LocalDate.now().toEpochDay() }
) {
    /** Emits the current day, so screens which stay open past midnight show the new missions. */
    private val currentDay: Flow<Long> = flow {
        while (true) {
            emit(today())
            delay(DAY_CHECK_INTERVAL_MS)
        }
    }.distinctUntilChanged()

    val player: Flow<PlayerState> =
        combine(currentDay, dao.observeSessions(), dao.observeDays(), Progression::compute)

    val mostOpenedToday: Flow<List<AppActivityEntity>> =
        currentDay.flatMapLatest { dao.observeMostOpened(it, MOST_OPENED_LIMIT) }

    suspend fun opensToday(packageName: String): Int = dao.getOpens(today(), packageName) ?: 0

    fun recordSession(session: FocusSessionEntity) = write { dao.insertSession(session) }

    fun recordOpen(packageName: String) = write { dao.record(today(), packageName, opens = 1) }

    fun recordResisted(packageName: String) = write { dao.record(today(), packageName, resisted = 1) }

    /** Statistics must never get in the way of launching an app, hence failures are only logged. */
    private fun write(block: suspend () -> Unit) {
        scope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ProgressRepository", "Unable to record activity", e)
            }
        }
    }

    private companion object {
        const val DAY_CHECK_INTERVAL_MS = 60_000L
        const val MOST_OPENED_LIMIT = 3
    }
}
