package de.brittytino.android.launcher.data

import de.brittytino.android.launcher.data.FocusModeRepository.FocusState
import de.brittytino.android.launcher.game.FocusSessionEntity
import java.time.Instant
import java.time.ZoneId

/**
 * The state machine behind Focus Mode.
 *
 * All timing is derived from persisted timestamps. There is no running timer which could get lost
 * when the process dies: whoever is interested in the current state (home screen, focus screen,
 * accessibility service) calls [tick] first, which applies everything that is overdue.
 *
 * Not thread safe, must only be used from the main thread.
 */
class FocusSessionController(
    val repository: FocusModeRepository,
    private val onSessionFinished: (FocusSessionEntity) -> Unit,
    private val clock: () -> Long = System::currentTimeMillis,
    private val zone: () -> ZoneId = ZoneId::systemDefault
) {
    private val isRunning get() = repository.focusState != FocusState.INACTIVE

    /** A pause keeps running while the user is asked to unlock. */
    private val isPaused
        get() = when (repository.focusState) {
            FocusState.PAUSED -> true
            FocusState.UNLOCK_PENDING -> repository.previousFocusState == FocusState.PAUSED
            else -> false
        }

    /** @param plannedMinutes duration of the session, 0 for an open-ended session */
    fun start(plannedMinutes: Int) {
        if (isRunning) return
        repository.sessionStartedAt = clock()
        repository.sessionPlannedMinutes = plannedMinutes
        repository.sessionPausedMillis = 0
        repository.pauseTimeRemaining = PAUSE_DURATION_MS
        // a new session isn't blocked by the previous session's cooldown
        repository.lastPauseTimestamp = 0
        repository.focusState = FocusState.ACTIVE
    }

    fun pause(): Boolean {
        tick()
        if (repository.focusState != FocusState.ACTIVE || pauseCooldownMillis() > 0) return false
        repository.lastPauseTimestamp = clock()
        repository.pauseTimeRemaining = PAUSE_DURATION_MS
        repository.focusState = FocusState.PAUSED
        return true
    }

    fun resume() {
        tick()
        if (repository.focusState != FocusState.PAUSED) return
        settlePause()
        repository.focusState = FocusState.ACTIVE
    }

    fun requestUnlock() {
        tick()
        val state = repository.focusState
        if (state != FocusState.ACTIVE && state != FocusState.PAUSED) return
        repository.previousFocusState = state
        repository.focusState = FocusState.UNLOCK_PENDING
    }

    fun cancelUnlock() {
        tick()
        if (repository.focusState != FocusState.UNLOCK_PENDING) return
        repository.focusState = if (repository.previousFocusState == FocusState.PAUSED) {
            FocusState.PAUSED
        } else {
            FocusState.ACTIVE
        }
    }

    /** Ends the session. A timed session which is stopped early doesn't count as completed. */
    fun stop() {
        tick()
        if (isRunning) finish(completed = repository.sessionPlannedMinutes == 0)
    }

    /** Applies overdue transitions: the end of a pause and the end of a timed session. */
    fun tick() {
        if (!isRunning) return
        if (isPaused && currentPauseMillis() >= PAUSE_DURATION_MS) {
            settlePause()
            if (repository.focusState == FocusState.PAUSED) {
                repository.focusState = FocusState.ACTIVE
            } else {
                repository.previousFocusState = FocusState.ACTIVE
            }
        }
        if (remainingMillis() == 0L) finish(completed = true)
    }

    /** Time spent focused in the current session, pauses don't count. */
    fun focusedMillis(): Long {
        // sessions started by versions without session tracking have no start time
        if (!isRunning || repository.sessionStartedAt == 0L) return 0
        val pause = if (isPaused) currentPauseMillis() else 0
        return (clock() - repository.sessionStartedAt - repository.sessionPausedMillis - pause)
            .coerceAtLeast(0)
    }

    /** Time until a timed session is completed, null if there is no session or it is open-ended. */
    fun remainingMillis(): Long? {
        val planned = repository.sessionPlannedMinutes
        if (!isRunning || planned == 0) return null
        return (planned * MINUTE_MS - focusedMillis()).coerceAtLeast(0)
    }

    fun pauseRemainingMillis(): Long =
        if (isPaused) PAUSE_DURATION_MS - currentPauseMillis() else PAUSE_DURATION_MS

    fun pauseCooldownMillis(): Long =
        (PAUSE_COOLDOWN_MS - (clock() - repository.lastPauseTimestamp)).coerceIn(0, PAUSE_COOLDOWN_MS)

    private fun currentPauseMillis(): Long =
        (clock() - repository.lastPauseTimestamp).coerceIn(0, PAUSE_DURATION_MS)

    private fun settlePause() {
        repository.sessionPausedMillis += currentPauseMillis()
    }

    private fun finish(completed: Boolean) {
        val planned = repository.sessionPlannedMinutes
        // A timed session may be noticed long after it ended, only the planned time counts.
        val focused = (focusedMillis() / MINUTE_MS).toInt()
            .let { if (planned > 0) it.coerceAtMost(planned) else it }
        val start = Instant.ofEpochMilli(repository.sessionStartedAt).atZone(zone())

        repository.focusState = FocusState.INACTIVE
        repository.sessionStartedAt = 0
        repository.sessionPlannedMinutes = 0
        repository.sessionPausedMillis = 0

        if (focused > 0) {
            onSessionFinished(
                FocusSessionEntity(
                    epochDay = start.toLocalDate().toEpochDay(),
                    startMinuteOfDay = start.hour * 60 + start.minute,
                    plannedMinutes = planned,
                    focusedMinutes = focused,
                    completed = completed
                )
            )
        }
    }

    companion object {
        private const val MINUTE_MS = 60_000L
        const val PAUSE_DURATION_MS = 2 * MINUTE_MS
        const val PAUSE_COOLDOWN_MS = 15 * MINUTE_MS
    }
}
