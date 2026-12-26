package de.brittytino.android.launcher.mindful

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import de.brittytino.android.launcher.ui.scene3d.isReducedMotion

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

/**
 * @param scale scale of a breathing object, read while drawing
 * @param inhaling true while breathing in
 */
class Breath(val scale: () -> Float, inhaling: State<Boolean>) {
    val inhaling by inhaling
}

/** Four seconds in, four seconds out. */
@Composable
fun rememberBreath(): Breath {
    val context = LocalContext.current
    val amplitude = remember { if (isReducedMotion(context)) 0f else 0.2f }
    // counts from 0 to 2, breathing in during the first half
    val phase = rememberInfiniteTransition(label = "breath").animateFloat(
        initialValue = 0f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            tween(BREATH_MS * 2, easing = LinearEasing),
            RepeatMode.Restart
        ),
        label = "phase"
    )
    return remember {
        Breath(
            scale = {
                val progress = if (phase.value < 1) phase.value else 2 - phase.value
                0.85f + amplitude * FastOutSlowInEasing.transform(progress)
            },
            inhaling = derivedStateOf { phase.value < 1 }
        )
    }
}

private const val BREATH_MS = 4000
