package gg.grounds.minigame.minestom

import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import net.minestom.server.timer.Scheduler

class MinestomGameTimerTest {

    /** One Minestom tick. Tick-scheduled tasks advance one step per call. */
    private fun Scheduler.advanceTicks(n: Int) = repeat(n) { processTick() }

    @Test
    fun `ticks once per second and completes after its duration`() {
        val scheduler = Scheduler.newScheduler()
        val timer = MinestomGameTimer(scheduler, "countdown", Duration.ofSeconds(2))
        val seenRemaining = mutableListOf<Long>()
        var completed = false
        timer.onTick { seenRemaining.add(it.seconds) }.onComplete { completed = true }

        timer.start()
        assertTrue(timer.isRunning)

        scheduler.advanceTicks(20) // 1s elapsed
        assertEquals(listOf(1L), seenRemaining)
        assertFalse(completed)
        assertTrue(timer.isRunning)

        scheduler.advanceTicks(20) // 2s elapsed → done
        assertEquals(listOf(1L, 0L), seenRemaining)
        assertTrue(completed)
        assertFalse(timer.isRunning)
    }

    @Test
    fun `pause freezes remaining time and resume continues`() {
        val scheduler = Scheduler.newScheduler()
        val timer = MinestomGameTimer(scheduler, "t", Duration.ofSeconds(3))

        timer.start()
        scheduler.advanceTicks(20) // remaining 2s
        timer.pause()
        assertFalse(timer.isRunning)
        val frozen = timer.remaining

        scheduler.advanceTicks(60) // paused: nothing ticks
        assertEquals(frozen, timer.remaining)
        assertEquals(Duration.ofSeconds(2), frozen)

        timer.resume()
        assertTrue(timer.isRunning)
        scheduler.advanceTicks(20) // remaining 1s
        assertEquals(Duration.ofSeconds(1), timer.remaining)
    }

    @Test
    fun `reset restores the full duration and stops the timer`() {
        val scheduler = Scheduler.newScheduler()
        val timer = MinestomGameTimer(scheduler, "t", Duration.ofSeconds(3))

        timer.start()
        scheduler.advanceTicks(40) // remaining 1s
        timer.reset()

        assertFalse(timer.isRunning)
        assertEquals(Duration.ofSeconds(3), timer.remaining)
    }

    @Test
    fun `cancel stops the timer without firing onComplete`() {
        val scheduler = Scheduler.newScheduler()
        val timer = MinestomGameTimer(scheduler, "t", Duration.ofSeconds(1))
        var completed = false
        timer.onComplete { completed = true }

        timer.start()
        timer.cancel()
        scheduler.advanceTicks(40)

        assertFalse(timer.isRunning)
        assertFalse(completed)
    }
}
