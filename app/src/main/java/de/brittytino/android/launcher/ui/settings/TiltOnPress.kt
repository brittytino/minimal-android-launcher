package de.brittytino.android.launcher.ui.settings

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.launch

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
