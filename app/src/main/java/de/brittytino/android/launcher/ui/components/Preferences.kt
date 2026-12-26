package de.brittytino.android.launcher.ui.components

import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import de.brittytino.android.launcher.preferences.LauncherPreferences

/** @return the value of a preference, always up to date */
@Composable
fun <T> preference(read: () -> T): State<T> {
    val current by rememberUpdatedState(read)
    // sets which were changed in place are equal to themselves
    val state = remember { mutableStateOf(read(), neverEqualPolicy()) }
    DisposableEffect(Unit) {
        val preferences = LauncherPreferences.getSharedPreferences()
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            state.value = current()
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        state.value = current()
        onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return state
}
