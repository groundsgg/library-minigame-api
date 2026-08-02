package gg.grounds.minigame.generator

import gg.grounds.minigame.event.GeneratorSpawnEvent
import gg.grounds.minigame.event.GeneratorTierChangeEvent
import gg.grounds.minigame.event.SimpleEventBus
import gg.grounds.minigame.event.on
import gg.grounds.minigame.geometry.GamePoint
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GeneratorTest {

    private val origin = GamePoint(0.0, 64.0, 0.0)

    private fun manager(bus: SimpleEventBus? = null) = SimpleGeneratorManager(bus)

    /** Ticks [times] and returns the total produced. */
    private fun SimpleGeneratorManager.run(times: Int): Int = (1..times).sumOf { tick() }

    @Test
    fun `a stopped generator never produces`() {
        val manager = manager()
        manager.create("g", "gold", origin, listOf(GeneratorTier(intervalTicks = 2)))

        assertEquals(0, manager.run(20))
    }

    @Test
    fun `production lands exactly on the initial delay then on each interval`() {
        val manager = manager()
        val produced = mutableListOf<Int>()
        manager.onProduce { _, amount -> produced.add(amount) }
        manager.create(
            "g",
            "gold",
            origin,
            listOf(GeneratorTier(intervalTicks = 5, amount = 2, initialDelayTicks = 3)),
        )
        manager.startAll()

        // Ticks 1 and 2 are still counting down.
        assertEquals(0, manager.run(2))
        // Tick 3 is the initial delay expiring.
        assertEquals(1, manager.tick())
        // Then every fifth tick.
        assertEquals(0, manager.run(4))
        assertEquals(1, manager.tick())

        assertEquals(listOf(2, 2), produced)
    }

    @Test
    fun `sub-second intervals are expressible`() {
        val manager = manager()
        // 11 ticks is 0.55s — a plain seconds-based API could not express it at all.
        manager.create("bronze", "bronze", origin, listOf(GeneratorTier(intervalTicks = 11)))
        manager.startAll()

        assertEquals(0, manager.run(10))
        assertEquals(1, manager.tick())
    }

    @Test
    fun `a cancelled production costs no time and is not counted`() {
        val bus = SimpleEventBus()
        val manager = manager(bus)
        var fulfilments = 0
        manager.onProduce { _, _ -> fulfilments++ }
        bus.on<GeneratorSpawnEvent> { it.cancel("paused") }
        val generator = manager.create("g", "gold", origin, listOf(GeneratorTier(2)))
        manager.startAll()

        assertEquals(0, manager.run(2))

        assertEquals(0, fulfilments)
        assertEquals(0L, generator.productionCount)
    }

    @Test
    fun `upgrade advances the tier and restarts the countdown`() {
        val bus = SimpleEventBus()
        val manager = manager(bus)
        val changes = mutableListOf<GeneratorTierChangeEvent>()
        bus.on<GeneratorTierChangeEvent> { changes.add(it) }
        val generator =
            manager.create(
                "g",
                "gold",
                origin,
                listOf(GeneratorTier(10), GeneratorTier(4, amount = 3)),
            )
        manager.startAll()
        manager.run(9) // one tick short of producing at tier 0

        assertEquals(1, manager.upgrade("gold"))

        // The countdown restarted at the new interval, so the pending tick is gone.
        assertEquals(0, manager.run(3))
        assertEquals(1, manager.tick())
        assertEquals(1, generator.tierIndex)
        assertEquals(1, changes.size)
        assertEquals(0, changes[0].previousTier)
    }

    @Test
    fun `upgrade at the top tier reports no change`() {
        val manager = manager()
        manager.create("g", "gold", origin, listOf(GeneratorTier(4)))

        assertEquals(0, manager.upgrade("gold"))
    }

    @Test
    fun `byType only touches its own type`() {
        val manager = manager()
        manager.create("a", "gold", origin, listOf(GeneratorTier(4), GeneratorTier(2)))
        manager.create("b", "iron", origin, listOf(GeneratorTier(4), GeneratorTier(2)))

        manager.upgrade("gold")

        assertEquals(1, manager.get("a")!!.tierIndex)
        assertEquals(0, manager.get("b")!!.tierIndex)
    }

    @Test
    fun `reset returns the generator to tier zero and stops it`() {
        val manager = manager()
        val generator =
            manager.create("g", "gold", origin, listOf(GeneratorTier(2), GeneratorTier(2)))
        manager.startAll()
        manager.run(4)
        generator.setTier(1)

        generator.reset()

        assertEquals(0, generator.tierIndex)
        assertEquals(0L, generator.productionCount)
        assertFalse(generator.isRunning)
    }

    @Test
    fun `stop preserves the remaining countdown`() {
        val manager = manager()
        val generator = manager.create("g", "gold", origin, listOf(GeneratorTier(5)))
        manager.startAll()
        manager.run(3)

        generator.stop()
        manager.run(10)
        assertEquals(2L, generator.ticksUntilNext)

        generator.start()
        assertEquals(0, manager.tick())
        assertEquals(1, manager.tick())
    }

    @Test
    fun `unsubscribing a produce handler stops it firing`() {
        val manager = manager()
        var calls = 0
        val subscription = manager.onProduce { _, _ -> calls++ }
        manager.create("g", "gold", origin, listOf(GeneratorTier(1)))
        manager.startAll()

        manager.tick()
        subscription.unsubscribe()
        manager.tick()

        assertEquals(1, calls)
    }

    @Test
    fun `tiers can be built from durations`() {
        val tier = GeneratorTier.every(Duration.ofSeconds(30), amount = 1)

        assertEquals(600L, tier.intervalTicks)
        assertEquals(Duration.ofSeconds(30), tier.interval)
    }

    @Test
    fun `a tier rejects a non-positive interval`() {
        assertTrue(runCatching { GeneratorTier(intervalTicks = 0) }.isFailure)
    }
}
