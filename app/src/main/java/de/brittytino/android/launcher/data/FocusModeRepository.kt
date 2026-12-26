package de.brittytino.android.launcher.data

import android.content.Context
import android.content.SharedPreferences
import java.security.SecureRandom
import android.telecom.TelecomManager
import androidx.preference.PreferenceManager

class FocusModeRepository(private val context: Context) {
    // Use the main default shared preferences so listeners in the launcher (like AppList) 
    // are notified when we change "is_active", triggering a UI refresh automatically.
    private val prefs: SharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)

    var focusState: FocusState
        get() = FocusState.valueOf(prefs.getString(KEY_FOCUS_STATE, FocusState.INACTIVE.name) ?: FocusState.INACTIVE.name)
        set(value) {
            prefs.edit()
                .putString(KEY_FOCUS_STATE, value.name)
                // Backward compatibility: ACTIVE/PAUSED/UNLOCK_PENDING are all "active" sessions logic-wise
                // but consumers should check focusState for granular control.
                .putBoolean(KEY_IS_ACTIVE, value != FocusState.INACTIVE)
                .apply()
        }

    var previousFocusState: FocusState
        get() = FocusState.valueOf(prefs.getString(KEY_PREVIOUS_FOCUS_STATE, FocusState.INACTIVE.name) ?: FocusState.INACTIVE.name)
        set(value) {
            prefs.edit().putString(KEY_PREVIOUS_FOCUS_STATE, value.name).apply()
        }

    // Deprecated: use focusState instead
    val isFocusActive: Boolean
        get() = focusState != FocusState.INACTIVE

    var focusApps: Set<String>
        get() = prefs.getStringSet(KEY_FOCUS_APPS, emptySet()) ?: emptySet()
        set(value) = prefs.edit().putStringSet(KEY_FOCUS_APPS, value).apply()

    var lockType: LockType
        get() = LockType.valueOf(prefs.getString(KEY_LOCK_TYPE, LockType.RANDOM_STRING.name) ?: LockType.RANDOM_STRING.name)
        set(value) = prefs.edit().putString(KEY_LOCK_TYPE, value.name).apply()

    var customPassword: String?
        get() = prefs.getString(KEY_CUSTOM_PASSWORD, null)
        set(value) {
            prefs.edit().putString(KEY_CUSTOM_PASSWORD, value).apply()
        }

    var isQuietMode: Boolean
        get() = prefs.getBoolean(KEY_QUIET_MODE, false)
        set(value) { 
            prefs.edit().putBoolean(KEY_QUIET_MODE, value).apply() 
        }
        
    var currentSessionPhrase: String?
        get() = prefs.getString(KEY_SESSION_PHRASE, null)
        set(value) {
            prefs.edit().putString(KEY_SESSION_PHRASE, value).apply()
        }

    var pauseTimeRemaining: Long
        get() = prefs.getLong(KEY_PAUSE_TIME_REMAINING, 120000L) // 2 minutes default
        set(value) = prefs.edit().putLong(KEY_PAUSE_TIME_REMAINING, value).apply()

    var lastPauseTimestamp: Long
        get() = prefs.getLong(KEY_LAST_PAUSE_TIMESTAMP, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_PAUSE_TIMESTAMP, value).apply()

    /** Wall clock time at which the current session was started. */
    var sessionStartedAt: Long
        get() = prefs.getLong(KEY_SESSION_STARTED_AT, 0L)
        set(value) = prefs.edit().putLong(KEY_SESSION_STARTED_AT, value).apply()

    /** Planned duration of the current session, 0 if it is open-ended. */
    var sessionPlannedMinutes: Int
        get() = prefs.getInt(KEY_SESSION_PLANNED_MINUTES, 0)
        set(value) = prefs.edit().putInt(KEY_SESSION_PLANNED_MINUTES, value).apply()

    /** Total duration of all finished pauses of the current session. */
    var sessionPausedMillis: Long
        get() = prefs.getLong(KEY_SESSION_PAUSED_MILLIS, 0L)
        set(value) = prefs.edit().putLong(KEY_SESSION_PAUSED_MILLIS, value).apply()

    /** Duration preselected in the UI. */
    var preferredMinutes: Int
        get() = prefs.getInt(KEY_PREFERRED_MINUTES, DEFAULT_SESSION_MINUTES)
        set(value) = prefs.edit().putInt(KEY_PREFERRED_MINUTES, value).apply()

    /** What the sessions are for, null if nothing was chosen. */
    var focusKind: FocusKind?
        get() = prefs.getString(KEY_KIND, null)
            ?.let { name -> FocusKind.entries.firstOrNull { it.name == name } }
        set(value) = prefs.edit().putString(KEY_KIND, value?.name).apply()

    // It must always be possible to make and receive calls, regardless of the vendor's phone app.
    private val defaultDialer: String? by lazy {
        (context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager)?.defaultDialerPackage
    }

    fun isAppAllowed(packageName: String): Boolean {
        if (packageName == defaultDialer) {
            return true
        }
        // Always allow system essentials and the launcher itself
        // com.android.settings removed to prevent Force Stop exploit in strict mode.
        // com.android.systemui allowed for basic nav, but strictly monitored by Service for shade/recents.
        if (packageName == "com.android.systemui" || 
            packageName == "com.google.android.dialer" || // Phone
            packageName == "com.android.dialer" ||
            packageName == "de.brittytino.android.launcher") {
            return true
        }
        return focusApps.contains(packageName)
    }

    companion object {
        const val KEY_FOCUS_STATE = "focus_state"
        private const val KEY_IS_ACTIVE = "is_active" // Legacy bool
        private const val KEY_FOCUS_APPS = "focus_apps"
        private const val KEY_LOCK_TYPE = "lock_type"
        private const val KEY_CUSTOM_PASSWORD = "custom_password"
        private const val KEY_QUIET_MODE = "quiet_mode"
        private const val KEY_SESSION_PHRASE = "session_phrase"
        private const val KEY_PREVIOUS_FOCUS_STATE = "previous_focus_state"
        private const val KEY_PAUSE_TIME_REMAINING = "pause_time_remaining"
        private const val KEY_LAST_PAUSE_TIMESTAMP = "last_pause_timestamp"
        private const val KEY_SESSION_STARTED_AT = "focus_session_started_at"
        private const val KEY_SESSION_PLANNED_MINUTES = "focus_session_planned_minutes"
        private const val KEY_SESSION_PAUSED_MILLIS = "focus_session_paused_millis"
        private const val KEY_KIND = "focus_kind"
        private const val KEY_PREFERRED_MINUTES = "focus_preferred_minutes"
        const val DEFAULT_SESSION_MINUTES = 25

        private const val PHRASE_LENGTH = 12
        private const val PHRASE_CHARS = "ABCDEFGHIJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789"

        /** These are only valid for this device, and none of them may end up in a file. */
        val PRIVATE_KEYS = setOf(
            KEY_FOCUS_STATE, KEY_IS_ACTIVE, KEY_LOCK_TYPE, KEY_CUSTOM_PASSWORD, KEY_SESSION_PHRASE,
            KEY_PREVIOUS_FOCUS_STATE, KEY_PAUSE_TIME_REMAINING, KEY_LAST_PAUSE_TIMESTAMP,
            KEY_SESSION_STARTED_AT, KEY_SESSION_PLANNED_MINUTES, KEY_SESSION_PAUSED_MILLIS
        )
    }

    /** Generates the phrase which is needed to end the next session early. */
    fun prepareSession() {
        currentSessionPhrase = SecureRandom().let { random ->
            (1..PHRASE_LENGTH).map { PHRASE_CHARS[random.nextInt(PHRASE_CHARS.length)] }.joinToString("")
        }
        // a session which was started by itself must not be impossible to end
        if (lockType == LockType.CUSTOM_PASSWORD && customPassword.isNullOrEmpty()) {
            lockType = LockType.RANDOM_STRING
        }
    }

    enum class LockType {
        RANDOM_STRING,
        CUSTOM_PASSWORD
    }

    enum class FocusState {
        INACTIVE,
        ACTIVE,
        PAUSED,
        UNLOCK_PENDING
    }
}
