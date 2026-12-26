package de.brittytino.android.launcher.ui.mascot

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import de.brittytino.android.launcher.R
import de.brittytino.android.launcher.game.Rank
import de.brittytino.android.launcher.preferences.LauncherPreferences
import de.brittytino.android.launcher.preferences.theme.SceneMotion

/**
 * The companion. Should be given a square.
 *
 * @param rank decides what it wears
 * @param mayFallAsleep whether it falls asleep when nothing happens for a while
 * @param interactive whether it can be poked and turned. Must be false wherever swipes have another
 * meaning, like on the home screen.
 */
@Composable
fun Mascot(
    mood: MascotMood,
    modifier: Modifier = Modifier,
    rank: Rank = Rank.DRIFTER,
    light: MascotLight = MascotLight(),
    mayFallAsleep: Boolean = true,
    interactive: Boolean = false
) {
    val context = LocalContext.current
    val motion = remember {
        if (isReducedMotion(context)) SceneMotion.OFF else LauncherPreferences.scene().motion()
    }
    var rendered by remember { mutableStateOf(false) }
    val view = remember { MascotView(context) { rendered = true } }

    LifecycleResumeEffect(view) {
        view.resume()
        onPauseOrDispose { view.pause() }
    }

    val touch = if (!interactive) Modifier else Modifier
        .pointerInput(view) { detectTapGestures { view.poke() } }
        .pointerInput(view) {
            val radiansPerPixel = 1 / 110.dp.toPx()
            detectHorizontalDragGestures { change, drag ->
                change.consume()
                view.turn(-drag * radiansPerPixel)
            }
        }

    Box(modifier.then(touch).clearAndSetSemantics { }) {
        // Until the first frame is ready, and on devices which are unable to render it.
        if (!rendered) {
            Image(painterResource(mood.stillImage), null, Modifier.fillMaxSize())
        }
        AndroidView(
            factory = { view },
            modifier = Modifier.fillMaxSize(),
            update = {
                it.setState(MascotState(mood, rank.ordinal, light, motion, mayFallAsleep))
            }
        )
    }
}

@get:DrawableRes
private val MascotMood.stillImage: Int
    get() = when (this) {
        MascotMood.IDLE, MascotMood.HAPPY -> R.drawable.mascot_idle
        MascotMood.CALM, MascotMood.BREATHING -> R.drawable.mascot_calm
        MascotMood.ASLEEP -> R.drawable.mascot_asleep
    }
