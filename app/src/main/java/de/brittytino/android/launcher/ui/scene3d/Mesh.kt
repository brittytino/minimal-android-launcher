package de.brittytino.android.launcher.ui.scene3d

import kotlin.math.sqrt

/**
 * A triangle mesh.
 *
 * @param vertices x, y, z of every vertex
 * @param triangles three vertex indices per face
 */
class Mesh(val vertices: FloatArray, val triangles: IntArray) {
    val vertexCount: Int get() = vertices.size / 3
    val faceCount: Int get() = triangles.size / 3

    /** Splits every face into four and pushes the new vertices onto the unit sphere. */
    fun subdivided(): Mesh {
        val newVertices = vertices.toMutableList()
        val midpoints = HashMap<Pair<Int, Int>, Int>()

        fun midpoint(a: Int, b: Int): Int = midpoints.getOrPut(minOf(a, b) to maxOf(a, b)) {
            val x = vertices[a * 3] + vertices[b * 3]
            val y = vertices[a * 3 + 1] + vertices[b * 3 + 1]
            val z = vertices[a * 3 + 2] + vertices[b * 3 + 2]
            val length = sqrt(x * x + y * y + z * z)
            newVertices += listOf(x / length, y / length, z / length)
            newVertices.size / 3 - 1
        }

        val newTriangles = ArrayList<Int>(triangles.size * 4)
        for (i in triangles.indices step 3) {
            val (a, b, c) = Triple(triangles[i], triangles[i + 1], triangles[i + 2])
            val ab = midpoint(a, b)
            val bc = midpoint(b, c)
            val ca = midpoint(c, a)
            newTriangles += listOf(a, ab, ca, b, bc, ab, c, ca, bc, ab, bc, ca)
        }
        return Mesh(newVertices.toFloatArray(), newTriangles.toIntArray())
    }

    /** Raises a pyramid of the given height above every face. Factors < 1 carve into the mesh. */
    fun spiked(factor: Float): Mesh {
        val newVertices = vertices.toMutableList()
        val newTriangles = ArrayList<Int>(triangles.size * 3)
        for (i in triangles.indices step 3) {
            val corners = intArrayOf(triangles[i], triangles[i + 1], triangles[i + 2])
            for (axis in 0..2) {
                newVertices += corners.sumOf { vertices[it * 3 + axis].toDouble() }.toFloat() / 3 * factor
            }
            val tip = newVertices.size / 3 - 1
            for (j in 0..2) {
                newTriangles += listOf(corners[j], corners[(j + 1) % 3], tip)
            }
        }
        return Mesh(newVertices.toFloatArray(), newTriangles.toIntArray())
    }

    companion object {
        /** All faces are wound counterclockwise when seen from the outside. */
        fun octahedron() = Mesh(
            floatArrayOf(1f, 0f, 0f, -1f, 0f, 0f, 0f, 1f, 0f, 0f, -1f, 0f, 0f, 0f, 1f, 0f, 0f, -1f),
            intArrayOf(
                0, 2, 4, 2, 1, 4, 1, 3, 4, 3, 0, 4,
                2, 0, 5, 1, 2, 5, 3, 1, 5, 0, 3, 5
            )
        )

        fun icosahedron(): Mesh {
            val phi = (1 + sqrt(5f)) / 2
            val s = 1 / sqrt(1 + phi * phi)
            val l = phi * s
            return Mesh(
                floatArrayOf(
                    -s, l, 0f, s, l, 0f, -s, -l, 0f, s, -l, 0f,
                    0f, -s, l, 0f, s, l, 0f, -s, -l, 0f, s, -l,
                    l, 0f, -s, l, 0f, s, -l, 0f, -s, -l, 0f, s
                ),
                intArrayOf(
                    0, 11, 5, 0, 5, 1, 0, 1, 7, 0, 7, 10, 0, 10, 11,
                    1, 5, 9, 5, 11, 4, 11, 10, 2, 10, 7, 6, 7, 1, 8,
                    3, 9, 4, 3, 4, 2, 3, 2, 6, 3, 6, 8, 3, 8, 9,
                    4, 9, 5, 2, 4, 11, 6, 2, 10, 8, 6, 7, 9, 8, 1
                )
            )
        }
    }
}
