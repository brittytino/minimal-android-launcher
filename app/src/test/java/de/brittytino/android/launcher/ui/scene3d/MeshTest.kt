package de.brittytino.android.launcher.ui.scene3d

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MeshTest {
    private val meshes = listOf(
        Mesh.octahedron(),
        Mesh.icosahedron(),
        Mesh.octahedron().subdivided().spiked(1.28f),
        Mesh.icosahedron().spiked(1.55f),
        Mesh.icosahedron().subdivided().spiked(1.32f)
    )

    @Test
    fun `closed meshes satisfy Euler's formula`() {
        meshes.forEach {
            // every edge is shared by two triangles
            assertEquals(2, it.vertexCount - it.faceCount * 3 / 2 + it.faceCount)
        }
    }

    /** Culling and lighting depend on it, a wrongly wound face is a hole. */
    @Test
    fun `all faces are wound counterclockwise`() {
        meshes.forEach { mesh ->
            for (i in mesh.triangles.indices step 3) {
                val (a, b, c) = List(3) { corner ->
                    List(3) { axis -> mesh.vertices[mesh.triangles[i + corner] * 3 + axis] }
                }
                val u = List(3) { b[it] - a[it] }
                val v = List(3) { c[it] - a[it] }
                val normal = listOf(
                    u[1] * v[2] - u[2] * v[1], u[2] * v[0] - u[0] * v[2], u[0] * v[1] - u[1] * v[0]
                )
                val outwards = (0..2).map { a[it] + b[it] + c[it] }
                assertTrue(normal.zip(outwards).sumOf { (n, o) -> (n * o).toDouble() } > 0)
            }
        }
    }

    @Test
    fun `subdividing keeps the vertices on the unit sphere`() {
        val mesh = Mesh.icosahedron().subdivided()
        assertEquals(80, mesh.faceCount)
        assertEquals(42, mesh.vertexCount)
        for (i in 0 until mesh.vertexCount) {
            val length = (0..2).sumOf { (mesh.vertices[i * 3 + it] * mesh.vertices[i * 3 + it]).toDouble() }
            assertEquals(1.0, length, 1e-4)
        }
    }
}
