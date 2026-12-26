package de.brittytino.android.launcher.ui.scene3d

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/** The scene is colored by the theme: what is there in primary, what was earned in tertiary. */
@Composable
fun rememberScenePalette(base: Color = MaterialTheme.colorScheme.primary): ScenePalette {
    val colors = MaterialTheme.colorScheme
    return remember(base, colors) {
        ScenePalette(
            shadow = mixColors(base.toArgb(), colors.background.toArgb(), 0.86f),
            base = mixColors(base.toArgb(), colors.background.toArgb(), 0.14f),
            rim = mixColors(base.toArgb(), Color.White.toArgb(), 0.45f),
            accent = colors.tertiary.toArgb(),
            track = colors.outlineVariant.toArgb()
        )
    }
}

/**
 * The core as a standalone element.
 *
 * @param interactive whether the core can be spun with a finger. Must be false wherever swipes
 * have another meaning, like on the home screen.
 * @param breath additional scale of the crystal, read while drawing
 */
@Composable
fun Core3D(
    model: CoreModel,
    modifier: Modifier = Modifier,
    clock: SceneClock = rememberSceneClock(),
    palette: ScenePalette = rememberScenePalette(),
    interactive: Boolean = false,
    breath: () -> Float = { 1f }
) {
    val scene = remember { CoreScene() }
    val scope = rememberCoroutineScope()
    val yaw = remember { Animatable(0f) }
    val pitch = remember { Animatable(0f) }
    val progress by animateFloatAsState(model.progress, tween(1200), label = "progress")

    val spin = if (!interactive) Modifier else Modifier.pointerInput(Unit) {
        val velocity = VelocityTracker()
        val radiansPerPixel = 1 / 140.dp.toPx()
        detectDragGestures(
            onDragStart = { velocity.resetTracking() },
            onDragEnd = {
                val fling = velocity.calculateVelocity()
                scope.launch { yaw.animateDecay(fling.x * radiansPerPixel, exponentialDecay(0.6f)) }
                scope.launch { pitch.animateTo(0f, spring(stiffness = Spring.StiffnessVeryLow)) }
            }
        ) { change, drag ->
            change.consume()
            velocity.addPosition(change.uptimeMillis, change.position)
            scope.launch { yaw.snapTo(yaw.value + drag.x * radiansPerPixel) }
            scope.launch {
                pitch.snapTo((pitch.value + drag.y * radiansPerPixel).coerceIn(-1.1f, 1.1f))
            }
        }
    }

    Canvas(modifier.then(spin)) {
        drawIntoCanvas {
            scene.draw(
                it.nativeCanvas,
                centerX = center.x, centerY = center.y,
                radius = size.minDimension / 2,
                time = clock.time,
                yaw = yaw.value + clock.tilt.x * 1.2f,
                pitch = pitch.value + clock.tilt.y * 0.8f,
                model = model.copy(progress = progress),
                palette = palette,
                scale = breath()
            )
        }
    }
}

/** Presses the touched corner of an element into the screen. */
fun Modifier.tiltOnPress(maxDegrees: Float = 7f): Modifier = composed {
    val scope = rememberCoroutineScope()
    val rotationX = remember { Animatable(0f) }
    val rotationY = remember { Animatable(0f) }
    val depth = remember { Animatable(1f) }

    pointerInput(maxDegrees) {
        awaitEachGesture {
            // Only observes, clicks and scrolling keep working.
            val down = awaitFirstDown(requireUnconsumed = false)
            val x = (down.position.x / size.width * 2 - 1).coerceIn(-1f, 1f)
            val y = (down.position.y / size.height * 2 - 1).coerceIn(-1f, 1f)
            scope.launch { rotationX.animateTo(-y * maxDegrees, spring(stiffness = 500f)) }
            scope.launch { rotationY.animateTo(x * maxDegrees, spring(stiffness = 500f)) }
            scope.launch { depth.animateTo(0.975f, spring(stiffness = 500f)) }
            waitForUpOrCancellation()
            val release = spring<Float>(dampingRatio = 0.45f, stiffness = 260f)
            scope.launch { rotationX.animateTo(0f, release) }
            scope.launch { rotationY.animateTo(0f, release) }
            scope.launch { depth.animateTo(1f, release) }
        }
    }.graphicsLayer {
        this.rotationX = rotationX.value
        this.rotationY = rotationY.value
        scaleX = depth.value
        scaleY = depth.value
        cameraDistance = 14f
        transformOrigin = TransformOrigin.Center
    }
}
