package de.brittytino.android.launcher.mindful

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.brittytino.android.launcher.ui.mascot.MascotAnimator
import kotlinx.coroutines.delay

/**
 * A full screen moment of reflection: a scene and a decision.
 * Side by side if the screen is wider than high, otherwise on top of each other.
 */
@Composable
fun InterruptionLayout(
    scene: @Composable (Modifier) -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        val details: @Composable (Modifier) -> Unit = { modifier ->
            Column(
                modifier = modifier
                    .widthIn(max = 440.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content
            )
        }
        if (maxWidth > maxHeight) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                scene(Modifier.fillMaxHeight(0.9f).aspectRatio(1f, matchHeightConstraintsFirst = true))
                details(Modifier)
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                scene(Modifier.weight(1f, fill = false).aspectRatio(1f).widthIn(max = 420.dp))
                details(Modifier)
            }
        }
    }
}

/** Four seconds in, four seconds out, at the same pace as the companion. */
@Composable
fun rememberInhaling(): State<Boolean> = produceState(true) {
    while (true) {
        delay((MascotAnimator.BREATH_SECONDS * 500).toLong())
        value = !value
    }
}
