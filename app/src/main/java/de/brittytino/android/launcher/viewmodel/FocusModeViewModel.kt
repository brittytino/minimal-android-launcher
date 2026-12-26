package de.brittytino.android.launcher.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.viewModelScope
import de.brittytino.android.launcher.apps.AbstractDetailedAppInfo
import de.brittytino.android.launcher.data.FocusKind
import de.brittytino.android.launcher.data.FocusModeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.security.SecureRandom

class FocusModeViewModel(application: Application) : AndroidViewModel(application) {
    private val controller = (application as de.brittytino.android.launcher.Application).focusController
    private val repository = controller.repository
    private val _appList = (application as de.brittytino.android.launcher.Application).apps 
    val appList: LiveData<List<AbstractDetailedAppInfo>> = _appList

    private val _focusState = MutableStateFlow(FocusStateModel(
        isActive = repository.focusState != FocusModeRepository.FocusState.INACTIVE,
        state = repository.focusState,
        focusApps = repository.focusApps,
        lockType = repository.lockType,
        isQuietMode = repository.isQuietMode,
        customPassword = repository.customPassword,
        pauseTimeRemaining = repository.pauseTimeRemaining,
        lastPauseTimestamp = repository.lastPauseTimestamp,
        plannedMinutes = repository.preferredMinutes,
        kind = repository.focusKind
    ))
    val focusState: StateFlow<FocusStateModel> = _focusState.asStateFlow()

    private val _unlockPhrase = MutableStateFlow(repository.currentSessionPhrase ?: generateRandomPhrase())
    val unlockPhrase: StateFlow<String> = _unlockPhrase.asStateFlow()

    init {
        viewModelScope.launch {
            // The controller owns the timing, this only keeps the countdown on screen up to date.
            // Nothing runs while nobody is looking.
            _focusState.subscriptionCount.map { it > 0 }.distinctUntilChanged()
                .collectLatest { observed ->
                    while (observed) {
                        controller.tick()
                        refreshState()
                        delay(TICK_INTERVAL_MS)
                    }
                }
        }
    }

    private fun refreshState() {
        val state = repository.focusState
        _focusState.value = FocusStateModel(
            isActive = state != FocusModeRepository.FocusState.INACTIVE,
            state = state,
            focusApps = repository.focusApps,
            lockType = repository.lockType,
            isQuietMode = repository.isQuietMode,
            customPassword = repository.customPassword,
            pauseTimeRemaining = controller.pauseRemainingMillis(),
            lastPauseTimestamp = repository.lastPauseTimestamp,
            plannedMinutes = if (state == FocusModeRepository.FocusState.INACTIVE) {
                repository.preferredMinutes
            } else {
                repository.sessionPlannedMinutes
            },
            kind = repository.focusKind,
            focusedMillis = controller.focusedMillis(),
            remainingMillis = controller.remainingMillis()
        )
        if (state != FocusModeRepository.FocusState.INACTIVE) {
            _unlockPhrase.value = repository.currentSessionPhrase ?: ""
        }
    }

    /** @param minutes duration of the next session, 0 for an open-ended session */
    fun setPlannedMinutes(minutes: Int) {
        repository.preferredMinutes = minutes
        refreshState()
    }

    /** Suggests a duration, which can still be changed afterwards. */
    fun setKind(kind: FocusKind) {
        repository.focusKind = kind
        setPlannedMinutes(kind.minutes)
    }

    fun updateFocusApps(packageName: String, isSelected: Boolean) {
        val current = _focusState.value.focusApps.toMutableSet()
        if (isSelected) current.add(packageName) else current.remove(packageName)
        repository.focusApps = current
        _focusState.value = _focusState.value.copy(focusApps = current)
    }

    fun setLockType(type: FocusModeRepository.LockType) {
        repository.lockType = type
        _focusState.value = _focusState.value.copy(lockType = type)
    }

    fun setCustomPassword(password: String?) {
        repository.customPassword = password
        _focusState.value = _focusState.value.copy(customPassword = password)
    }

    fun setQuietMode(enabled: Boolean) {
        repository.isQuietMode = enabled
        _focusState.value = _focusState.value.copy(isQuietMode = enabled)
    }

    // Returns null if success, else error message (e.g. password required)
    fun confirmStartFocus(): String? {
        if (_focusState.value.lockType == FocusModeRepository.LockType.CUSTOM_PASSWORD && 
            _focusState.value.customPassword.isNullOrEmpty()) {
            return "Password setup required" 
        }

        val phrase = generateRandomPhrase()
        repository.currentSessionPhrase = phrase
        controller.start(repository.preferredMinutes)
        refreshState()
        return null
    }

    // Returns remaining cooldown in millis, or 0 if allowed
    fun getPauseCooldownCallback(): Long = controller.pauseCooldownMillis()

    fun pauseFocus() {
        controller.pause()
        refreshState()
    }

    fun resumeFocus() {
        controller.resume()
        refreshState()
    }

    fun stopFocus() {
        controller.stop()
        repository.currentSessionPhrase = null
        refreshState()
    }

    fun requestUnlock() {
        controller.requestUnlock()
        refreshState()
    }

    fun cancelUnlock() {
        controller.cancelUnlock()
        refreshState()
    }

    private fun generateRandomPhrase(): String {
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
        val sr = SecureRandom()
        return (1..12)
            .map { chars[sr.nextInt(chars.length)] }
            .joinToString("")
    }

    data class FocusStateModel(
        val isActive: Boolean,
        val state: FocusModeRepository.FocusState,
        val focusApps: Set<String>,
        val lockType: FocusModeRepository.LockType,
        val isQuietMode: Boolean,
        val customPassword: String?,
        val pauseTimeRemaining: Long,
        val lastPauseTimestamp: Long,
        /** 0 if the session is open-ended */
        val plannedMinutes: Int = 0,
        val kind: FocusKind? = null,
        val focusedMillis: Long = 0,
        /** null if there is no session or it is open-ended */
        val remainingMillis: Long? = null
    )

    private companion object {
        const val TICK_INTERVAL_MS = 500L
    }
}

