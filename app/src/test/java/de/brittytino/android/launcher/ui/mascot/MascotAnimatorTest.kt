package de.brittytino.android.launcher.ui.mascot

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MascotAnimatorTest {
    private val animator = MascotAnimator(Random(1))
    private val pose = animator.pose

    private fun run(seconds: Float, frame: Float = 1 / 30f, each: () -> Unit = {}) {
        repeat((seconds / frame).toInt()) {
            animator.update(frame)
            each()
        }
    }

    @Test
    fun `waves after waking up and stops again`() {
        run(1.6f)
        assertTrue(pose.wave > 0.9f)
        run(3f)
        assertEquals(0f, pose.wave, 0.01f)
    }

    @Test
    fun `blinks from time to time but looks most of the time`() {
        var closed = 0
        run(30f) { if (pose.lid > 0.5f) closed++ }
        assertTrue("closed for $closed frames", closed in 10..200)
    }

    @Test
    fun `falls asleep and closes its eyes`() {
        animator.mood = MascotMood.ASLEEP
        run(5f)
        assertEquals(1f, pose.sleep, 0.01f)
        assertEquals(1f, pose.lid, 0.01f)
    }

    @Test
    fun `lands on the ground after a hop`() {
        var highest = 0f
        animator.poke()
        run(1f) { highest = maxOf(highest, pose.hop) }
        assertTrue(highest in 0.1f..0.25f)
        assertEquals(0f, pose.hop, 0f)
    }

    @Test
    fun `turns back to the user`() {
        animator.turn(2f)
        run(0.1f)
        assertTrue(pose.yaw > 1f)
        run(8f)
        assertEquals(MascotPose.RESTING_YAW, pose.yaw, 0.02f)
    }

    @Test
    fun `every pose stays within its limits at any frame rate`() {
        MascotMood.entries.forEach { mood ->
            animator.mood = mood
            listOf(1 / 60f, 1 / 30f, 0.1f).forEach { frame ->
                run(6f, frame) {
                    listOf(pose.lid, pose.calm, pose.sleep, pose.wave, pose.joy)
                        .forEach { assertTrue("$mood: $it", it in 0f..1f) }
                    assertTrue(pose.lookX in -1f..1f && pose.lookY in -1f..1f)
                }
            }
        }
    }
}
