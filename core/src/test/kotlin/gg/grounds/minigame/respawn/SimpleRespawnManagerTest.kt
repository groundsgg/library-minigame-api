package gg.grounds.minigame.respawn

import gg.grounds.minigame.event.RespawnCountdownEvent
import gg.grounds.minigame.event.RespawnEvent
import gg.grounds.minigame.event.RespawnScheduledEvent
import gg.grounds.minigame.event.SimpleEventBus
import gg.grounds.minigame.event.on
import gg.grounds.minigame.geometry.GamePoint
import gg.grounds.minigame.spectator.SimpleSpectatorManager
import gg.grounds.minigame.spectator.SpectatorReason
import gg.grounds.minigame.team.SimpleTeamManager
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SimpleRespawnManagerTest {

    private val player = UUID.randomUUID()
    private val spawn = GamePoint(10.0, 64.0, 10.0)

    /** Ticks [times] and returns how many players respawned in total. */
    private fun RespawnManager.run(times: Int): Int = (1..times).sumOf { tick() }

    @Test
    fun `the default policy eliminates`() {
        val manager = SimpleRespawnManager()

        assertIs<RespawnDecision.Eliminate>(manager.requestRespawn(player))
        assertFalse(manager.isPending(player))
    }

    @Test
    fun `a respawn lands exactly on the delay`() {
        val manager = SimpleRespawnManager(RespawnPolicy.after(3))
        val respawned = mutableListOf<UUID>()
        manager.onRespawn { id, _ -> respawned.add(id) }

        manager.requestRespawn(player)

        assertEquals(0, manager.run(2))
        assertEquals(3L, manager.remainingTicks(player)?.plus(2))
        assertEquals(1, manager.tick())
        assertEquals(listOf(player), respawned)
        assertFalse(manager.isPending(player))
    }

    @Test
    fun `a zero delay respawns on the next tick`() {
        val manager = SimpleRespawnManager(RespawnPolicy.after(0))
        manager.requestRespawn(player)

        assertEquals(1, manager.tick())
    }

    @Test
    fun `eliminating marks the team and moves the player to spectating`() {
        val bus = SimpleEventBus()
        val teams = SimpleTeamManager(bus)
        val spectators = SimpleSpectatorManager(bus)
        val red = teams.createTeam("red", "Red")
        teams.assignPlayer(player, red)
        val manager = SimpleRespawnManager(RespawnPolicy.never(), bus, teams, spectators)

        manager.requestRespawn(player)

        assertTrue(teams.isEliminated(player))
        assertTrue(spectators.isSpectator(player))
        assertEquals(SpectatorReason.ELIMINATED, spectators.reasonFor(player))
    }

    @Test
    fun `without a team manager and spectators, eliminating only reports the decision`() {
        val manager = SimpleRespawnManager(RespawnPolicy.never())

        assertIs<RespawnDecision.Eliminate>(manager.requestRespawn(player))
    }

    @Test
    fun `a cancelled schedule neither queues nor eliminates`() {
        val bus = SimpleEventBus()
        val teams = SimpleTeamManager(bus)
        val spectators = SimpleSpectatorManager(bus)
        val red = teams.createTeam("red", "Red")
        teams.assignPlayer(player, red)
        val manager = SimpleRespawnManager(RespawnPolicy.never(), bus, teams, spectators)
        bus.on<RespawnScheduledEvent> { it.cancel("the game handles this one") }

        manager.requestRespawn(player)

        // The important half: a veto must not silently still end their match.
        assertFalse(teams.isEliminated(player))
        assertFalse(spectators.isSpectator(player))
        assertFalse(manager.isPending(player))
    }

    @Test
    fun `a cancelled respawn drops the entry and does not fulfil`() {
        val bus = SimpleEventBus()
        val manager = SimpleRespawnManager(RespawnPolicy.after(1), bus)
        var fulfilments = 0
        manager.onRespawn { _, _ -> fulfilments++ }
        bus.on<RespawnEvent> { it.cancel() }

        manager.requestRespawn(player)

        assertEquals(0, manager.tick())
        assertEquals(0, fulfilments)
        assertFalse(manager.isPending(player))
    }

    @Test
    fun `a listener can redirect the respawn point`() {
        val bus = SimpleEventBus()
        val elsewhere = GamePoint(99.0, 70.0, 99.0)
        val manager = SimpleRespawnManager(RespawnPolicy.after(1), bus, spawnResolver = { spawn })
        var landedAt: GamePoint? = null
        manager.onRespawn { _, point -> landedAt = point }
        bus.on<RespawnEvent> { it.point = elsewhere }

        manager.requestRespawn(player)
        manager.tick()

        assertEquals(elsewhere, landedAt)
    }

    @Test
    fun `the spawn resolver fills in a point the decision did not carry`() {
        val manager = SimpleRespawnManager(RespawnPolicy.after(1), spawnResolver = { spawn })
        var landedAt: GamePoint? = null
        manager.onRespawn { _, point -> landedAt = point }

        manager.requestRespawn(player)
        manager.tick()

        assertEquals(spawn, landedAt)
    }

    @Test
    fun `a point on the decision wins over the resolver`() {
        val explicit = GamePoint(1.0, 1.0, 1.0)
        val manager =
            SimpleRespawnManager(
                RespawnPolicy { RespawnDecision.Respawn(1, explicit) },
                spawnResolver = { spawn },
            )
        var landedAt: GamePoint? = null
        manager.onRespawn { _, point -> landedAt = point }

        manager.requestRespawn(player)
        manager.tick()

        assertEquals(explicit, landedAt)
    }

    @Test
    fun `the countdown fires once per second, not once per tick`() {
        val bus = SimpleEventBus()
        val manager = SimpleRespawnManager(RespawnPolicy.after(60), bus)
        val seconds = mutableListOf<Int>()
        bus.on<RespawnCountdownEvent> { seconds.add(it.remainingSeconds) }

        manager.requestRespawn(player)
        manager.run(60)

        assertEquals(listOf(2, 1, 0), seconds)
    }

    @Test
    fun `cancel removes a queued respawn`() {
        val manager = SimpleRespawnManager(RespawnPolicy.after(5))
        manager.requestRespawn(player)

        assertTrue(manager.cancel(player))
        assertFalse(manager.cancel(player))
        assertEquals(0, manager.run(10))
    }

    @Test
    fun `schedule queues without consulting the policy`() {
        val manager = SimpleRespawnManager(RespawnPolicy.never())

        manager.schedule(player, delayTicks = 1)

        assertTrue(manager.isPending(player))
        assertEquals(1, manager.tick())
    }

    @Test
    fun `a conditional policy switches with the condition`() {
        var alive = true
        val manager = SimpleRespawnManager(RespawnPolicy.conditional(20) { alive })

        assertIs<RespawnDecision.Respawn>(manager.requestRespawn(player))

        alive = false
        assertIs<RespawnDecision.Eliminate>(manager.requestRespawn(player))
    }

    @Test
    fun `the policy can be replaced mid-match`() {
        val manager = SimpleRespawnManager(RespawnPolicy.after(1))
        manager.policy = RespawnPolicy.never()

        assertIs<RespawnDecision.Eliminate>(manager.requestRespawn(player))
    }

    @Test
    fun `several players count down independently`() {
        val manager = SimpleRespawnManager(RespawnPolicy.never())
        val other = UUID.randomUUID()
        manager.schedule(player, 2)
        manager.schedule(other, 4)

        assertEquals(1, manager.run(2))
        assertTrue(manager.isPending(other))
        assertEquals(1, manager.run(2))
        assertTrue(manager.pending().isEmpty())
    }

    @Test
    fun `clear drops everything without respawning`() {
        val manager = SimpleRespawnManager(RespawnPolicy.after(5))
        var fulfilments = 0
        manager.onRespawn { _, _ -> fulfilments++ }
        manager.requestRespawn(player)

        manager.clear()

        assertEquals(0, manager.run(10))
        assertEquals(0, fulfilments)
        assertNull(manager.remainingTicks(player))
    }

    @Test
    fun `a negative delay is rejected`() {
        assertTrue(runCatching { RespawnDecision.Respawn(-1) }.isFailure)
    }
}
