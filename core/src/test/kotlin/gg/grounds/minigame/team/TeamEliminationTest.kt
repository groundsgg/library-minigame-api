package gg.grounds.minigame.team

import gg.grounds.minigame.event.PlayerEliminateEvent
import gg.grounds.minigame.event.SimpleEventBus
import gg.grounds.minigame.event.TeamEliminateEvent
import gg.grounds.minigame.event.on
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TeamEliminationTest {

    @Test
    fun `eliminating a player publishes once, even if repeated`() {
        val bus = SimpleEventBus()
        val manager = SimpleTeamManager(bus)
        val red = manager.createTeam("red", "Red")
        val player = UUID.randomUUID()
        manager.assignPlayer(player, red)
        var eliminations = 0
        bus.on<PlayerEliminateEvent> { eliminations++ }

        manager.eliminatePlayer(player)
        manager.eliminatePlayer(player)

        assertEquals(1, eliminations)
    }

    @Test
    fun `the team event fires only when the last survivor is out`() {
        val bus = SimpleEventBus()
        val manager = SimpleTeamManager(bus)
        val red = manager.createTeam("red", "Red")
        val first = UUID.randomUUID()
        val second = UUID.randomUUID()
        manager.assignPlayer(first, red)
        manager.assignPlayer(second, red)
        val eliminatedTeams = mutableListOf<Team>()
        bus.on<TeamEliminateEvent> { eliminatedTeams.add(it.team) }

        manager.eliminatePlayer(first)
        assertTrue(eliminatedTeams.isEmpty())

        manager.eliminatePlayer(second)
        assertEquals(listOf(red), eliminatedTeams)
    }

    @Test
    fun `a listener on the team event already sees the final state`() {
        val bus = SimpleEventBus()
        val manager = SimpleTeamManager(bus)
        val red = manager.createTeam("red", "Red")
        val player = UUID.randomUUID()
        manager.assignPlayer(player, red)
        var aliveTeamsWhenNotified = -1
        bus.on<TeamEliminateEvent> { aliveTeamsWhenNotified = manager.getAliveTeams().size }

        manager.eliminatePlayer(player)

        assertEquals(0, aliveTeamsWhenNotified)
    }

    @Test
    fun `an empty team is neither alive nor eliminated`() {
        val manager = SimpleTeamManager()
        val red = manager.createTeam("red", "Red")

        assertFalse(manager.isTeamEliminated(red))
        assertTrue(manager.getAliveTeams().isEmpty())
        assertTrue(manager.getTeamsWithPlayers().isEmpty())
    }

    @Test
    fun `getAliveTeams is the win condition`() {
        val manager = SimpleTeamManager()
        val red = manager.createTeam("red", "Red")
        val blue = manager.createTeam("blue", "Blue")
        val redPlayer = UUID.randomUUID()
        val bluePlayer = UUID.randomUUID()
        manager.assignPlayer(redPlayer, red)
        manager.assignPlayer(bluePlayer, blue)

        manager.eliminatePlayer(bluePlayer)

        assertEquals(listOf(red), manager.getAliveTeams())
    }

    @Test
    fun `resetEliminations puts everyone back in the running`() {
        val manager = SimpleTeamManager()
        val red = manager.createTeam("red", "Red")
        val player = UUID.randomUUID()
        manager.assignPlayer(player, red)
        manager.eliminatePlayer(player)

        manager.resetEliminations()

        assertFalse(manager.isEliminated(player))
        assertEquals(listOf(red), manager.getAliveTeams())
    }

    @Test
    fun `maxSize governs isFull and remaining slots`() {
        val manager = SimpleTeamManager()
        val red = manager.createTeam("red", "Red", maxSize = 2)

        assertFalse(red.isFull())
        assertEquals(2, red.remainingSlots())

        manager.assignPlayer(UUID.randomUUID(), red)
        manager.assignPlayer(UUID.randomUUID(), red)

        assertTrue(red.isFull())
        assertEquals(0, red.remainingSlots())
    }

    @Test
    fun `a team with no max is never full`() {
        val red = SimpleTeamManager().createTeam("red", "Red")
        repeat(100) { red.addPlayer(UUID.randomUUID()) }

        assertFalse(red.isFull())
        assertEquals(Int.MAX_VALUE, red.remainingSlots())
    }

    @Test
    fun `findAvailableTeam picks the emptiest team with room`() {
        val manager = SimpleTeamManager()
        val red = manager.createTeam("red", "Red", maxSize = 2)
        val blue = manager.createTeam("blue", "Blue", maxSize = 2)
        manager.assignPlayer(UUID.randomUUID(), red)

        assertEquals(blue, manager.findAvailableTeam())
    }

    @Test
    fun `findAvailableTeam returns null when every team is full`() {
        val manager = SimpleTeamManager()
        val red = manager.createTeam("red", "Red", maxSize = 1)
        manager.assignPlayer(UUID.randomUUID(), red)

        assertNull(manager.findAvailableTeam())
    }
}
