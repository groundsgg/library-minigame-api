package gg.grounds.minigame.spectator

import gg.grounds.minigame.event.SimpleEventBus
import gg.grounds.minigame.event.SpectatorAddEvent
import gg.grounds.minigame.event.SpectatorRemoveEvent
import gg.grounds.minigame.event.on
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SimpleSpectatorManagerTest {

    @Test
    fun `add marks the player and records the reason`() {
        val manager = SimpleSpectatorManager()
        val player = UUID.randomUUID()

        assertTrue(manager.add(player, SpectatorReason.ELIMINATED))

        assertTrue(manager.isSpectator(player))
        assertEquals(SpectatorReason.ELIMINATED, manager.reasonFor(player))
    }

    @Test
    fun `add returns false when the player already spectates for the same reason`() {
        val manager = SimpleSpectatorManager()
        val player = UUID.randomUUID()

        manager.add(player, SpectatorReason.LATE_JOIN)

        assertFalse(manager.add(player, SpectatorReason.LATE_JOIN))
    }

    @Test
    fun `changing the reason republishes without counting as a new spectator`() {
        val bus = SimpleEventBus()
        val manager = SimpleSpectatorManager(bus)
        val player = UUID.randomUUID()
        val events = mutableListOf<SpectatorAddEvent>()
        bus.on<SpectatorAddEvent> { events.add(it) }

        manager.add(player, SpectatorReason.LATE_JOIN)
        val secondCallWasNew = manager.add(player, SpectatorReason.ELIMINATED)

        assertFalse(secondCallWasNew)
        assertEquals(2, events.size)
        assertNull(events[0].previousReason)
        assertEquals(SpectatorReason.LATE_JOIN, events[1].previousReason)
        assertEquals(SpectatorReason.ELIMINATED, manager.reasonFor(player))
    }

    @Test
    fun `remove returns the player to play and publishes once`() {
        val bus = SimpleEventBus()
        val manager = SimpleSpectatorManager(bus)
        val player = UUID.randomUUID()
        var removals = 0
        bus.on<SpectatorRemoveEvent> { removals++ }

        manager.add(player)

        assertTrue(manager.remove(player))
        assertFalse(manager.remove(player))
        assertFalse(manager.isSpectator(player))
        assertNull(manager.reasonFor(player))
        assertEquals(1, removals)
    }

    @Test
    fun `withReason filters by reason`() {
        val manager = SimpleSpectatorManager()
        val eliminated = UUID.randomUUID()
        val staff = UUID.randomUUID()

        manager.add(eliminated, SpectatorReason.ELIMINATED)
        manager.add(staff, SpectatorReason.STAFF)

        assertEquals(setOf(staff), manager.withReason(SpectatorReason.STAFF))
    }

    @Test
    fun `clear removes everyone and fires one event each`() {
        val bus = SimpleEventBus()
        val manager = SimpleSpectatorManager(bus)
        var removals = 0
        bus.on<SpectatorRemoveEvent> { removals++ }

        repeat(3) { manager.add(UUID.randomUUID()) }
        manager.clear()

        assertTrue(manager.spectators.isEmpty())
        assertEquals(3, removals)
    }

    @Test
    fun `works without an event bus`() {
        val manager = SimpleSpectatorManager(null)
        val player = UUID.randomUUID()

        manager.add(player)

        assertTrue(manager.isSpectator(player))
    }
}
