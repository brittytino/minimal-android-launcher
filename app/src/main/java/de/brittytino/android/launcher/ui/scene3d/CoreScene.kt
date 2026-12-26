package de.brittytino.android.launcher.ui.scene3d

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import de.brittytino.android.launcher.game.Rank
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Colors of the scene as ARGB values. */
data class ScenePalette(val shadow: Int, val base: Int, val rim: Int, val accent: Int, val track: Int)

/**
 * What the core looks like. The shape is earned: it gains facets with every [Rank].
 *
 * @param progress lit fraction of the ring
 * @param satellites whether each of the small orbiting crystals is lit
 */
data class CoreModel(
    val rank: Rank = Rank.DRIFTER,
    val progress: Float = 0f,
    val satellites: List<Boolean> = emptyList()
)

/**
 * The centerpiece of the launcher: a crystal, surrounded by a progress ring and one satellite per
 * mission.
 */
class CoreScene {
    private val renderer = SceneRenderer()
    private val octahedron = Mesh.octahedron()
    private val meshes = HashMap<Rank, Mesh>()

    private val glow = Paint(Paint.ANTI_ALIAS_FLAG)
    private var glowX = 0f
    private var glowY = 0f
    private var glowRadius = 0f
    private var glowColor = 0

    private fun meshFor(rank: Rank): Mesh = meshes.getOrPut(rank) {
        when (rank) {
            Rank.DRIFTER -> Mesh.octahedron().spiked(1.14f)
            Rank.SCOUT -> Mesh.icosahedron()
            Rank.NAVIGATOR -> Mesh.octahedron().subdivided().spiked(1.28f)
            Rank.COMMANDER -> Mesh.icosahedron().spiked(1.55f)
            Rank.SENTINEL -> Mesh.icosahedron().subdivided()
            Rank.LUMINARY -> Mesh.icosahedron().subdivided().spiked(1.32f)
        }
    }

    /**
     * @param radius distance from the center to the outer edge of the scene in pixels
     * @param time seconds, drives the idle movement
     * @param scale additional scale of the crystal, used for breathing
     */
    fun draw(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        radius: Float,
        time: Float,
        yaw: Float,
        pitch: Float,
        model: CoreModel,
        palette: ScenePalette,
        scale: Float = 1f
    ) {
        drawGlow(canvas, centerX, centerY, radius, palette)

        val unit = radius / SCENE_RADIUS
        renderer.begin(centerX, centerY, unit)

        // The crystal turns on its own, ring and satellites only react to the user.
        renderer.setRotation(yaw + time * 0.35f, pitch + 0.12f * sin(time * 0.6f))
        renderer.mesh(
            meshFor(model.rank),
            CRYSTAL_SCALE * scale,
            palette.shadow, palette.base, palette.rim
        )

        renderer.setRotation(yaw * 0.4f, RING_TILT + pitch * 0.6f)
        val lit = (model.progress.coerceIn(0f, 1f) * RING_SEGMENTS).toInt()
        for (i in 0 until RING_SEGMENTS) {
            val from = RING_START - i * SEGMENT_ANGLE
            renderer.ringSegment(
                from, from - SEGMENT_ANGLE * 0.72f,
                if (i < lit) 1.42f else 1.47f, 1.56f, 0f,
                if (i < lit) palette.accent else palette.track
            )
        }

        val satellites = model.satellites
        for (i in satellites.indices) {
            val angle = time * 0.22f + i * (2 * PI.toFloat() / satellites.size)
            val color = if (satellites[i]) palette.accent else palette.track
            renderer.mesh(
                octahedron, if (satellites[i]) 0.13f else 0.09f,
                mixColors(color, palette.shadow, 0.55f), color, palette.rim,
                x = cos(angle) * 1.85f, z = sin(angle) * 1.85f
            )
        }
        renderer.end(canvas)
    }

    private fun drawGlow(canvas: Canvas, x: Float, y: Float, radius: Float, palette: ScenePalette) {
        if (radius <= 0) return
        if (x != glowX || y != glowY || radius != glowRadius || palette.base != glowColor) {
            glowX = x
            glowY = y
            glowRadius = radius
            glowColor = palette.base
            glow.shader = RadialGradient(
                x, y, radius,
                intArrayOf(withAlpha(palette.base, 0.26f), withAlpha(palette.base, 0.07f), 0),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(x, y, radius, glow)
    }

    companion object {
        /** World units from the center to the outermost satellite, including perspective. */
        private const val SCENE_RADIUS = 2.6f
        private const val CRYSTAL_SCALE = 1.02f
        private const val RING_SEGMENTS = 60
        private const val SEGMENT_ANGLE = (2 * PI / RING_SEGMENTS).toFloat()
        private const val RING_START = (PI / 2).toFloat()
        private const val RING_TILT = 0.42f
    }
}

/** Dust floating at different distances. Moves with the device to give the scene depth. */
class DustField(count: Int = 70, seed: Int = 7) {
    private val random = Random(seed)
    private val dust = FloatArray(count * 3) { random.nextFloat() }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    fun draw(
        canvas: Canvas, width: Float, height: Float, density: Float,
        time: Float, shiftX: Float, shiftY: Float, color: Int
    ) {
        for (i in dust.indices step 3) {
            val near = dust[i + 2]
            val x = Math.floorMod(((dust[i] + shiftX * near * 0.12f) * PRECISION).toInt(), PRECISION)
            val y = Math.floorMod(
                ((dust[i + 1] + shiftY * near * 0.12f - time * near * 0.004f) * PRECISION).toInt(), PRECISION
            )
            paint.color = withAlpha(color, 0.10f + near * near * 0.45f)
            canvas.drawCircle(
                x * width / PRECISION, y * height / PRECISION,
                (0.4f + near * 1.1f) * density, paint
            )
        }
    }

    private companion object {
        const val PRECISION = 100_000
    }
}
