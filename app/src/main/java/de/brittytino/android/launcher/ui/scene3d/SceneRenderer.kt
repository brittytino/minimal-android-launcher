package de.brittytino.android.launcher.ui.scene3d

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A small software 3D pipeline: rotate, light, project, sort by depth, paint back to front.
 *
 * The scenes consist of a few hundred faces. Drawing those with a regular [Canvas] is cheap and,
 * unlike a GL surface, composes with other views, works on every device and stops costing anything
 * the moment nothing is redrawn. All buffers are reused, drawing a frame does not allocate.
 *
 * Coordinate system: x to the right, y up, z towards the viewer.
 */
class SceneRenderer(private val capacity: Int = 640) {
    // screen coordinates of up to four corners per polygon
    private val points = FloatArray(capacity * 8)
    private val corners = IntArray(capacity)
    private val colors = IntArray(capacity)
    private val outlines = IntArray(capacity)
    private val depths = FloatArray(capacity)
    private val order = IntArray(capacity)
    private var count = 0

    private val rotation = FloatArray(9)
    private var transformed = FloatArray(0)

    private var centerX = 0f
    private var centerY = 0f
    private var unit = 1f

    private val path = Path()
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
    }

    /** @param unit size of one world unit in pixels at depth 0 */
    fun begin(centerX: Float, centerY: Float, unit: Float) {
        this.centerX = centerX
        this.centerY = centerY
        this.unit = unit
        count = 0
        setRotation(0f, 0f)
    }

    /** Rotates by [yaw] around the vertical axis, then by [pitch] around the horizontal axis. */
    fun setRotation(yaw: Float, pitch: Float) {
        val cy = cos(yaw)
        val sy = sin(yaw)
        val cp = cos(pitch)
        val sp = sin(pitch)
        rotation[0] = cy; rotation[1] = 0f; rotation[2] = sy
        rotation[3] = sp * sy; rotation[4] = cp; rotation[5] = -sp * cy
        rotation[6] = -cp * sy; rotation[7] = sp; rotation[8] = cp * cy
    }

    private fun rotatedX(x: Float, y: Float, z: Float) = rotation[0] * x + rotation[1] * y + rotation[2] * z
    private fun rotatedY(x: Float, y: Float, z: Float) = rotation[3] * x + rotation[4] * y + rotation[5] * z
    private fun rotatedZ(x: Float, y: Float, z: Float) = rotation[6] * x + rotation[7] * y + rotation[8] * z

    /**
     * Adds a flat shaded mesh, scaled by [scale] and moved to ([x], [y], [z]) before rotation.
     * Faces pointing away from the viewer are drawn as well if [translucent] is set.
     *
     * @param shadow color of faces turned away from the light
     * @param base color of faces turned towards the light
     * @param rim color of faces seen at a grazing angle
     */
    fun mesh(
        mesh: Mesh,
        scale: Float,
        shadow: Int,
        base: Int,
        rim: Int,
        x: Float = 0f,
        y: Float = 0f,
        z: Float = 0f,
        translucent: Boolean = false
    ) {
        if (transformed.size < mesh.vertices.size) transformed = FloatArray(mesh.vertices.size)
        val v = transformed
        for (i in 0 until mesh.vertexCount) {
            val vx = mesh.vertices[i * 3] * scale + x
            val vy = mesh.vertices[i * 3 + 1] * scale + y
            val vz = mesh.vertices[i * 3 + 2] * scale + z
            v[i * 3] = rotatedX(vx, vy, vz)
            v[i * 3 + 1] = rotatedY(vx, vy, vz)
            v[i * 3 + 2] = rotatedZ(vx, vy, vz)
        }
        for (face in 0 until mesh.faceCount) {
            if (count >= capacity) return
            val a = mesh.triangles[face * 3] * 3
            val b = mesh.triangles[face * 3 + 1] * 3
            val c = mesh.triangles[face * 3 + 2] * 3

            val ux = v[b] - v[a]
            val uy = v[b + 1] - v[a + 1]
            val uz = v[b + 2] - v[a + 2]
            val wx = v[c] - v[a]
            val wy = v[c + 1] - v[a + 1]
            val wz = v[c + 2] - v[a + 2]
            var nx = uy * wz - uz * wy
            var ny = uz * wx - ux * wz
            var nz = ux * wy - uy * wx
            val length = sqrt(nx * nx + ny * ny + nz * nz)
            if (length == 0f) continue
            nx /= length; ny /= length; nz /= length

            // direction from the camera to the face, the scene is viewed in perspective
            val facing = -(nx * v[a] + ny * v[a + 1] + nz * (v[a + 2] - CAMERA_DISTANCE))
            if (facing <= 0 && !translucent) continue

            val diffuse = (nx * LIGHT_X + ny * LIGHT_Y + nz * LIGHT_Z).coerceIn(0f, 1f)
            val grazing = 1 - nz.coerceIn(0f, 1f)
            val lit = mixColors(shadow, base, diffuse)
            val glancing = mixColors(lit, rim, grazing * grazing * grazing * 0.75f)
            var highlight = (nx * HALF_X + ny * HALF_Y + nz * HALF_Z).coerceIn(0f, 1f)
            repeat(HIGHLIGHT_SQUARINGS) { highlight *= highlight }
            val color = mixColors(glancing, WHITE, highlight * 0.5f)

            val index = count++
            put(index, 0, v[a], v[a + 1], v[a + 2])
            put(index, 1, v[b], v[b + 1], v[b + 2])
            put(index, 2, v[c], v[c + 1], v[c + 2])
            corners[index] = 3
            depths[index] = (v[a + 2] + v[b + 2] + v[c + 2]) / 3
            colors[index] = color
            // covers the hairline gaps between neighbouring antialiased faces
            outlines[index] = mixColors(color, rim, 0.22f)
        }
    }

    /**
     * Adds a segment of a flat ring around the vertical axis.
     *
     * @param from start angle in radians
     * @param to end angle in radians
     */
    fun ringSegment(from: Float, to: Float, inner: Float, outer: Float, height: Float, color: Int) {
        if (count >= capacity) return
        val index = count++
        val x0 = cos(from)
        val z0 = sin(from)
        val x1 = cos(to)
        val z1 = sin(to)
        var depth = 0f
        depth += corner(index, 0, x0 * inner, height, z0 * inner)
        depth += corner(index, 1, x0 * outer, height, z0 * outer)
        depth += corner(index, 2, x1 * outer, height, z1 * outer)
        depth += corner(index, 3, x1 * inner, height, z1 * inner)
        corners[index] = 4
        depths[index] = depth / 4
        colors[index] = color
        outlines[index] = 0
    }

    private fun corner(index: Int, corner: Int, x: Float, y: Float, z: Float): Float {
        val depth = rotatedZ(x, y, z)
        put(index, corner, rotatedX(x, y, z), rotatedY(x, y, z), depth)
        return depth
    }

    private fun put(index: Int, corner: Int, x: Float, y: Float, z: Float) {
        val perspective = perspectiveAt(z) * unit
        points[index * 8 + corner * 2] = centerX + x * perspective
        points[index * 8 + corner * 2 + 1] = centerY - y * perspective
    }

    /** Paints everything added since [begin], the farthest polygons first. */
    fun end(canvas: Canvas) {
        sortByDepth()
        stroke.strokeWidth = (unit * 0.008f).coerceAtLeast(1f)
        for (i in 0 until count) {
            val index = order[i]
            path.rewind()
            path.moveTo(points[index * 8], points[index * 8 + 1])
            for (corner in 1 until corners[index]) {
                path.lineTo(points[index * 8 + corner * 2], points[index * 8 + corner * 2 + 1])
            }
            path.close()
            fill.color = colors[index]
            canvas.drawPath(path, fill)
            if (outlines[index] != 0) {
                stroke.color = outlines[index]
                canvas.drawPath(path, stroke)
            }
        }
    }

    /** Insertion sort: doesn't allocate and is fast enough for a few hundred polygons. */
    private fun sortByDepth() {
        for (i in 0 until count) {
            val depth = depths[i]
            var j = i - 1
            while (j >= 0 && depths[order[j]] > depth) {
                order[j + 1] = order[j]
                j--
            }
            order[j + 1] = i
        }
    }

    companion object {
        private const val CAMERA_DISTANCE = 5f

        // normalized direction towards the light: from the upper left, in front of the scene
        private const val LIGHT_X = -0.48f
        private const val LIGHT_Y = 0.64f
        private const val LIGHT_Z = 0.6f

        // halfway between the light and the viewer, faces pointing there reflect the light
        private const val HALF_X = -0.268f
        private const val HALF_Y = 0.358f
        private const val HALF_Z = 0.894f

        /** Every squaring makes the highlight smaller. */
        private const val HIGHLIGHT_SQUARINGS = 4
        private const val WHITE = 0xFFFFFFFF.toInt()

        /** Magnification of things at depth [z], 1 at the center of the scene. */
        internal fun perspectiveAt(z: Float): Float =
            CAMERA_DISTANCE / (CAMERA_DISTANCE - z).coerceAtLeast(0.1f)
    }
}

/** Blends two ARGB colors, [amount] = 0 returns [from] and [amount] = 1 returns [to]. */
internal fun mixColors(from: Int, to: Int, amount: Float): Int {
    val t = (amount.coerceIn(0f, 1f) * 256).toInt()
    fun channel(shift: Int): Int {
        val a = from ushr shift and 0xff
        val b = to ushr shift and 0xff
        return (a + ((b - a) * t shr 8)) shl shift
    }
    return channel(24) or channel(16) or channel(8) or channel(0)
}

/** Replaces the alpha of an ARGB color. */
internal fun withAlpha(color: Int, alpha: Float): Int =
    (color and 0xffffff) or ((alpha.coerceIn(0f, 1f) * 255).toInt() shl 24)
