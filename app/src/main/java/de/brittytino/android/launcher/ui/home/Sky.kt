package de.brittytino.android.launcher.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import de.brittytino.android.launcher.ui.mascot.MascotLight
import de.brittytino.android.launcher.ui.mascot.isReducedMotion
import kotlinx.coroutines.delay
import java.time.LocalTime
import kotlin.random.Random

/** Colors of the landscape. White text has to be readable on [top] and on [near]. */
internal data class SkyColors(
    val top: Color,
    val horizon: Color,
    val far: Color,
    val middle: Color,
    val near: Color,
    val sun: Color,
    val stars: Float
) {
    /** The companion is lit by the same sky. */
    val light
        get() = MascotLight(
            sun.red, sun.green, sun.blue,
            0.3f + horizon.red * 0.45f, 0.35f + horizon.green * 0.5f, 0.45f + horizon.blue * 0.55f
        )
}

private val NIGHT = SkyColors(
    Color(0xFF0B1430), Color(0xFF34508C), Color(0xFF2A4273), Color(0xFF1C3158), Color(0xFF122240),
    Color(0xFFB9CBFF), 1f
)
private val DAWN = SkyColors(
    Color(0xFF3F4C8F), Color(0xFFFFB38A), Color(0xFFB0748F), Color(0xFF6E5583), Color(0xFF3B3D66),
    Color(0xFFFFD9B0), 0.15f
)
private val DAY = SkyColors(
    Color(0xFF1C62BD), Color(0xFFA9DCF5), Color(0xFF7DBFC4), Color(0xFF3D9484), Color(0xFF1D5F58),
    Color(0xFFFFEFD2), 0f
)
private val DUSK = SkyColors(
    Color(0xFF353A7C), Color(0xFFFF8F6B), Color(0xFFA85F7E), Color(0xFF66456F), Color(0xFF332E56),
    Color(0xFFFFC08A), 0.25f
)

private val KEYFRAMES = listOf(
    0f to NIGHT, 5f to NIGHT, 6.75f to DAWN, 9f to DAY, 17f to DAY, 19f to DUSK, 21f to NIGHT, 24f to NIGHT
)

/** @param hour time of the day, 0..24 */
internal fun skyAt(hour: Float): SkyColors {
    val next = KEYFRAMES.indexOfFirst { hour < it.first }.takeIf { it > 0 } ?: return NIGHT
    val (fromHour, from) = KEYFRAMES[next - 1]
    val (toHour, to) = KEYFRAMES[next]
    val t = (hour - fromHour) / (toHour - fromHour)
    return SkyColors(
        lerp(from.top, to.top, t), lerp(from.horizon, to.horizon, t),
        lerp(from.far, to.far, t), lerp(from.middle, to.middle, t), lerp(from.near, to.near, t),
        lerp(from.sun, to.sun, t), from.stars + (to.stars - from.stars) * t
    )
}

/** The sky follows the time of the day. */
@Composable
internal fun rememberSky(): SkyColors {
    val sky by produceState(skyAt(currentHour())) {
        while (true) {
            delay(5 * 60_000L)
            value = skyAt(currentHour())
        }
    }
    return sky
}

private fun currentHour() = LocalTime.now().toSecondOfDay() / 3600f

/** A layer of hills. [distance]: 0 = right in front, 1 = at the horizon. */
private class Hills(val distance: Float, val outline: List<Pair<Float, Float>>) {
    fun DrawScope.draw(path: Path, brush: Brush, rise: Float) {
        val points = outline.map { (x, y) -> Offset(x * size.width, y * size.height + rise) }
        path.rewind()
        path.moveTo(points.first().x, points.first().y)
        for (i in 1 until points.size) {
            val (a, b) = points[i - 1] to points[i]
            val middle = (a.x + b.x) / 2
            path.cubicTo(middle, a.y, middle, b.y, b.x, b.y)
        }
        path.lineTo(size.width * 1.1f, size.height * 1.3f)
        path.lineTo(-size.width * 0.1f, size.height * 1.3f)
        path.close()
        drawPath(path, brush)
    }
}

/**
 * Sky, clouds and hills. The layers glide into place when the user returns, the near ones move
 * farther than the distant ones. After that the landscape is a still image.
 *
 * @param ground fraction of the height at which the companion stands
 */
@Composable
internal fun Landscape(sky: SkyColors, ground: Float) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val arrival = remember { Animatable(1f) }
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if (isReducedMotion(context)) return@repeatOnLifecycle
            arrival.snapTo(0f)
            arrival.animateTo(1f, tween(1400, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)))
        }
    }

    val layers = remember(ground) {
        listOf(
            Hills(1f, listOf(-0.1f to ground - 0.10f, 0.22f to ground - 0.17f, 0.55f to ground - 0.09f, 0.86f to ground - 0.20f, 1.1f to ground - 0.13f)),
            Hills(0.55f, listOf(-0.1f to ground - 0.11f, 0.12f to ground - 0.08f, 0.46f to ground - 0.045f, 0.80f to ground - 0.085f, 1.1f to ground - 0.12f)),
            Hills(0f, listOf(-0.1f to ground + 0.03f, 0.40f to ground - 0.035f, 0.78f to ground - 0.01f, 1.1f to ground + 0.05f))
        )
    }
    val stars = remember { Random(11).let { r -> List(70) { Triple(r.nextFloat(), r.nextFloat(), r.nextFloat()) } } }
    val path = remember { Path() }

    Canvas(Modifier.fillMaxSize()) {
        val away = 1 - arrival.value
        val horizon = size.height * (ground - 0.08f)
        drawRect(Brush.verticalGradient(listOf(sky.top, sky.horizon), endY = horizon))

        if (sky.stars > 0f) {
            stars.forEach { (x, y, z) ->
                drawCircle(
                    Color.White.copy(alpha = sky.stars * (0.25f + 0.65f * z)),
                    (0.5f + z).dp.toPx(),
                    Offset(x * size.width, y * horizon * 0.85f)
                )
            }
        }

        // sun or moon with its halo, off to the side
        val sun = Offset(size.width * 0.84f, horizon * 0.47f + away * 40.dp.toPx())
        val radius = 26.dp.toPx()
        drawCircle(
            Brush.radialGradient(listOf(sky.sun.copy(alpha = 0.55f), Color.Transparent), sun, radius * 5),
            radius * 5, sun
        )
        drawCircle(sky.sun, radius, sun)

        cloud(Offset(size.width * (0.20f - away * 0.16f), horizon * 0.60f), 1f, sky)
        cloud(Offset(size.width * (0.90f + away * 0.10f), horizon * 0.78f), 0.7f, sky)

        layers.zip(listOf(sky.far, sky.middle, sky.near)).forEach { (hills, color) ->
            val rise = away * (1.15f - hills.distance) * 90.dp.toPx()
            // lit from the upper right, like everything else
            val brush = Brush.linearGradient(
                listOf(lerp(color, sky.sun, 0.20f - 0.10f * hills.distance), color),
                start = Offset(size.width * 0.9f, size.height * (ground - 0.2f)),
                end = Offset(size.width * 0.35f, size.height * (ground + 0.16f))
            )
            with(hills) { draw(path, brush, rise) }
        }
    }
}

private fun DrawScope.cloud(center: Offset, scale: Float, sky: SkyColors) {
    val unit = 15.dp.toPx() * scale
    val color = lerp(sky.horizon, Color.White, 0.55f * (1 - sky.stars)).copy(alpha = 0.55f - 0.30f * sky.stars)
    drawPath(cloudPath(center, unit), color)
}

private fun cloudPath(center: Offset, unit: Float) = Path().apply {
    fun puff(x: Float, y: Float, r: Float) = Path().apply {
        addOval(Rect(center + Offset(x, y) * unit, r * unit))
    }
    // united, otherwise overlapping puffs would be visible
    listOf(puff(-1.6f, 0.1f, 1.1f), puff(0f, -0.7f, 1.6f), puff(1.7f, 0f, 1.2f), puff(2.9f, 0.4f, 0.8f), puff(-2.7f, 0.45f, 0.75f))
        .forEach { op(this, it, PathOperation.Union) }
}
