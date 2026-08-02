package gg.grounds.minigame.world

import gg.grounds.minigame.geometry.GamePoint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AbstractBlockTrackerTest {

    /** Records what would have been cleared, instead of touching a world. */
    private class RecordingTracker : AbstractBlockTracker() {
        val removed = mutableListOf<GamePoint>()

        override fun removeBlock(point: GamePoint) {
            removed.add(point)
        }
    }

    @Test
    fun `an untracked block is not tracked`() {
        assertFalse(RecordingTracker().isTracked(GamePoint(0.0, 64.0, 0.0)))
    }

    @Test
    fun `any point inside a block identifies that block`() {
        val tracker = RecordingTracker()
        tracker.track(GamePoint(10.0, 64.0, 10.0))

        assertTrue(tracker.isTracked(GamePoint(10.9, 64.4, 10.2)))
        assertFalse(tracker.isTracked(GamePoint(11.0, 64.0, 10.0)))
    }

    @Test
    fun `tracking the same block twice counts once`() {
        val tracker = RecordingTracker()
        tracker.track(GamePoint(1.0, 64.0, 1.0))
        tracker.track(GamePoint(1.5, 64.5, 1.5))

        assertEquals(1, tracker.size)
    }

    @Test
    fun `untrack forgets the block`() {
        val tracker = RecordingTracker()
        tracker.track(GamePoint(1.0, 64.0, 1.0))

        tracker.untrack(GamePoint(1.0, 64.0, 1.0))

        assertEquals(0, tracker.size)
        assertFalse(tracker.isTracked(GamePoint(1.0, 64.0, 1.0)))
    }

    @Test
    fun `restoreAll clears from the top down`() {
        val tracker = RecordingTracker()
        tracker.track(GamePoint(0.0, 64.0, 0.0))
        tracker.track(GamePoint(0.0, 67.0, 0.0))
        tracker.track(GamePoint(0.0, 65.0, 0.0))

        tracker.restoreAll()

        // Highest first, so nothing is ever left unsupported and popped as an item.
        assertEquals(listOf(67, 65, 64), tracker.removed.map { it.blockY })
        assertEquals(0, tracker.size)
    }

    @Test
    fun `clear forgets everything without touching the world`() {
        val tracker = RecordingTracker()
        tracker.track(GamePoint(0.0, 64.0, 0.0))

        tracker.clear()

        assertEquals(0, tracker.size)
        assertTrue(tracker.removed.isEmpty())
    }

    @Test
    fun `tracked reports block-aligned points`() {
        val tracker = RecordingTracker()
        tracker.track(GamePoint(3.7, 64.2, -2.9))

        assertEquals(setOf(GamePoint(3.0, 64.0, -3.0)), tracker.tracked())
    }
}
