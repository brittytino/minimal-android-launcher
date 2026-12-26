package de.brittytino.android.launcher.ui.home

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import de.brittytino.android.launcher.preferences.theme.FoxWallpaper
import de.brittytino.android.launcher.ui.mascot.MascotLight
import kotlin.random.Random

/** Colors of the landscape. White text has to be readable on [top] and on [near]. */
internal data class SkyColors(
    val top: Color,
    val horizon: Color,
    val far: Color,
    val middle: Color,
    val near: Color,
    val sun: Color,
    val stars: Float = 0f,
    val trees: Color = near,
    val snow: Boolean = false
) {
    /** The companion is lit by the same sky. */
    val light
        get() = MascotLight(
            sun.red, sun.green, sun.blue,
            0.3f + horizon.red * 0.45f, 0.35f + horizon.green * 0.5f, 0.45f + horizon.blue * 0.55f
        )
}

private val MEADOW = SkyColors(
    Color(0xFF1C62BD), Color(0xFFA9DCF5), Color(0xFF7DBFC4), Color(0xFF3D9484), Color(0xFF1D5F58),
    Color(0xFFFFEFD2), trees = Color(0xFF23766A)
)
private val SUNSET = SkyColors(
    Color(0xFF353A7C), Color(0xFFFF8F6B), Color(0xFFA85F7E), Color(0xFF66456F), Color(0xFF332E56),
    Color(0xFFFFC08A), stars = 0.25f, trees = Color(0xFF453560)
)
private val MOONLIGHT = SkyColors(
    Color(0xFF0B1430), Color(0xFF34508C), Color(0xFF2A4273), Color(0xFF1C3158), Color(0xFF122240),
    Color(0xFFB9CBFF), stars = 1f, trees = Color(0xFF14284A)
)
private val AUTUMN = SkyColors(
    Color(0xFF2F5D86), Color(0xFFFFE0B0), Color(0xFFD79A5B), Color(0xFFB5602F), Color(0xFF6B3418),
    Color(0xFFFFE9C2), trees = Color(0xFF8E4420)
)
private val SNOW = SkyColors(
    Color(0xFF3C6C9E), Color(0xFFDCEBF5), Color(0xFFB4CCDF), Color(0xFF86A8C4), Color(0xFF52799B),
    Color(0xFFFFF6E6), trees = Color(0xFF3F6C74), snow = true
)

internal val FoxWallpaper.sky
    get() = when (this) {
        // only used as light for the companion
        FoxWallpaper.PHONE, FoxWallpaper.MEADOW -> MEADOW
        FoxWallpaper.SUNSET -> SUNSET
        FoxWallpaper.MOONLIGHT -> MOONLIGHT
        FoxWallpaper.AUTUMN -> AUTUMN
        FoxWallpaper.SNOW -> SNOW
    }

/** @return a layer of hills which passes through the [points], given as fractions of the [size] */
private fun hills(size: Size, vararg points: Pair<Float, Float>) = Path().apply {
    val outline = points.map { (x, y) -> Offset(x * size.width, y * size.height) }
    moveTo(outline.first().x, outline.first().y)
    outline.zipWithNext().forEach { (a, b) ->
        val middle = (a.x + b.x) / 2
        cubicTo(middle, a.y, middle, b.y, b.x, b.y)
    }
    lineTo(size.width * 1.1f, size.height * 1.1f)
    lineTo(-size.width * 0.1f, size.height * 1.1f)
    close()
}

/**
 * One of the fox wallpapers: a still image which fits to every screen. It is only drawn again when
 * its size changes.
 *
 * @param ground fraction of the height at which the companion stands
 */
@Composable
internal fun Landscape(wallpaper: FoxWallpaper, ground: Float, modifier: Modifier = Modifier) {
    val sky = wallpaper.sky
    Spacer(modifier.fillMaxSize().drawWithCache {
        // Also looks good as a small preview.
        val unit = minOf(1.dp.toPx(), minOf(size.width, size.height) / 360f)
        val horizon = size.height * (ground - 0.08f)
        val far = hills(size, -0.1f to ground - 0.10f, 0.22f to ground - 0.17f, 0.55f to ground - 0.09f, 0.86f to ground - 0.20f, 1.1f to ground - 0.13f)
        val middle = hills(size, -0.1f to ground - 0.11f, 0.12f to ground - 0.08f, 0.46f to ground - 0.045f, 0.80f to ground - 0.085f, 1.1f to ground - 0.12f)
        val near = hills(size, -0.1f to ground + 0.03f, 0.40f to ground - 0.035f, 0.78f to ground - 0.01f, 1.1f to ground + 0.05f)
        val random = Random(11)
        val stars = List(if (sky.stars > 0f || sky.snow) 70 else 0) {
            Triple(random.nextFloat(), random.nextFloat(), random.nextFloat())
        }
        val clouds = Path().apply {
            op(cloud(Offset(size.width * 0.20f, horizon * 0.60f), 15 * unit), cloud(Offset(size.width * 0.90f, horizon * 0.78f), 10 * unit), PathOperation.Union)
        }
        val sun = Offset(size.width * 0.84f, horizon * 0.47f)

        // lit from the upper right, like everything else
        fun lit(color: Color, distance: Float) = Brush.linearGradient(
            listOf(lerp(color, sky.sun, 0.20f - 0.10f * distance), color),
            start = Offset(size.width * 0.9f, size.height * (ground - 0.2f)),
            end = Offset(size.width * 0.35f, size.height * (ground + 0.16f))
        )

        onDrawBehind {
            drawRect(Brush.verticalGradient(listOf(sky.top, sky.horizon), endY = horizon))
            if (!sky.snow) stars.forEach { (x, y, z) ->
                drawCircle(
                    Color.White.copy(alpha = sky.stars * (0.25f + 0.65f * z)), (0.5f + z) * unit,
                    Offset(x * size.width, y * horizon * 0.85f)
                )
            }
            // sun or moon with its halo, off to the side
            drawCircle(
                Brush.radialGradient(listOf(sky.sun.copy(alpha = 0.55f), Color.Transparent), sun, 130 * unit),
                130 * unit, sun
            )
            drawCircle(sky.sun, 26 * unit, sun)
            drawPath(
                clouds,
                lerp(sky.horizon, Color.White, 0.55f * (1 - sky.stars)).copy(alpha = 0.55f - 0.30f * sky.stars)
            )

            drawPath(far, lit(sky.far, 1f))
            for ((x, y, height) in FOREST) {
                pine(Offset(x * size.width, (ground + y) * size.height), height * unit, sky)
            }
            drawPath(middle, lit(sky.middle, 0.55f))
            drawPath(near, lit(sky.near, 0f))
            pawPrints(ground, unit, lerp(sky.near, sky.sun, 0.22f))
            if (sky.snow) stars.forEach { (x, y, z) ->
                drawCircle(
                    Color.White.copy(alpha = 0.35f + 0.5f * z), (1.2f + 1.8f * z) * unit,
                    Offset(x * size.width, y * size.height)
                )
            }
        }
    })
}

/** Trees which stand behind the hill in the middle. x, y relative to the ground, height */
private val FOREST = listOf(
    Triple(0.04f, -0.075f, 74f), Triple(0.13f, -0.060f, 96f), Triple(0.22f, -0.052f, 66f),
    Triple(0.70f, -0.050f, 60f), Triple(0.79f, -0.062f, 88f), Triple(0.88f, -0.070f, 108f), Triple(0.97f, -0.082f, 72f)
)

private fun DrawScope.pine(foot: Offset, height: Float, sky: SkyColors) {
    val path = Path()
    for (layer in 0..2) {
        val top = foot.y - height * (1 - layer * 0.24f)
        val bottom = top + height * 0.46f
        val half = height * (0.15f + layer * 0.055f)
        path.moveTo(foot.x, top)
        path.lineTo(foot.x + half, bottom)
        path.quadraticTo(foot.x, bottom + height * 0.05f, foot.x - half, bottom)
        path.close()
    }
    drawPath(path, sky.trees)
    if (sky.snow) {
        val cap = Path().apply {
            moveTo(foot.x, foot.y - height)
            lineTo(foot.x + height * 0.07f, foot.y - height * 0.78f)
            quadraticTo(foot.x, foot.y - height * 0.72f, foot.x - height * 0.07f, foot.y - height * 0.78f)
            close()
        }
        drawPath(cap, Color(0xFFF4F9FD))
    }
}

/** Somebody walked across the hill. */
private fun DrawScope.pawPrints(ground: Float, unit: Float, color: Color) {
    val steps = 7
    for (i in 0 until steps) {
        val t = i / (steps - 1f)
        val center = Offset(
            size.width * (0.10f + 0.80f * t),
            size.height * (ground + (1 - ground) * (0.86f - 0.42f * t)) + (if (i % 2 == 0) 7 else -7) * unit
        )
        val r = (7.5f - 2.5f * t) * unit
        rotate(62f, center) {
            drawOval(color, center - Offset(r, r * 0.55f), Size(2 * r, 1.6f * r), alpha = 0.55f)
            for (toe in -1..1) {
                drawCircle(
                    color, r * 0.42f,
                    center + Offset(toe * r * 0.85f, -r * (if (toe == 0) 1.45f else 1.1f)), alpha = 0.55f
                )
            }
        }
    }
}

private fun cloud(center: Offset, unit: Float) = Path().apply {
    fun puff(x: Float, y: Float, r: Float) = Path().apply {
        addOval(Rect(center + Offset(x, y) * unit, r * unit))
    }
    // united, otherwise overlapping puffs would be visible
    listOf(puff(-1.6f, 0.1f, 1.1f), puff(0f, -0.7f, 1.6f), puff(1.7f, 0f, 1.2f), puff(2.9f, 0.4f, 0.8f), puff(-2.7f, 0.45f, 0.75f))
        .forEach { op(this, it, PathOperation.Union) }
}
