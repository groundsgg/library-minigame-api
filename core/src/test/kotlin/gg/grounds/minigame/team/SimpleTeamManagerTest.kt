package gg.grounds.minigame.team

import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SimpleTeamManagerTest {

    @Test
    fun `createTeam returns team with correct properties`() {
        val manager = SimpleTeamManager()
        val team = manager.createTeam("red", "Red Team", TeamColor.RED)

        assertEquals("red", team.id)
        assertEquals("Red Team", team.name)
        assertEquals(TeamColor.RED, team.color)
    }

    @Test
    fun `getTeam returns created team`() {
        val manager = SimpleTeamManager()
        manager.createTeam("blue", "Blue Team", TeamColor.BLUE)

        val team = manager.getTeam("blue")
        assertNotNull(team)
        assertEquals("blue", team.id)
    }

    @Test
    fun `getTeam returns null for unknown id`() {
        val manager = SimpleTeamManager()
        assertNull(manager.getTeam("nonexistent"))
    }

    @Test
    fun `getAllTeams returns all created teams`() {
        val manager = SimpleTeamManager()
        manager.createTeam("red", "Red", TeamColor.RED)
        manager.createTeam("blue", "Blue", TeamColor.BLUE)

        assertEquals(2, manager.getAllTeams().size)
    }

    @Test
    fun `removeTeam removes team and unassigns players`() {
        val manager = SimpleTeamManager()
        val team = manager.createTeam("red", "Red", TeamColor.RED)
        val player = UUID.randomUUID()

        manager.assignPlayer(player, team)
        manager.removeTeam("red")

        assertNull(manager.getTeam("red"))
        assertNull(manager.getPlayerTeam(player))
    }

    @Test
    fun `assignPlayer adds player to team`() {
        val manager = SimpleTeamManager()
        val team = manager.createTeam("red", "Red", TeamColor.RED)
        val player = UUID.randomUUID()

        manager.assignPlayer(player, team)

        assertEquals(team, manager.getPlayerTeam(player))
        assertTrue(team.hasPlayer(player))
    }

    @Test
    fun `assignPlayer to new team removes from previous team`() {
        val manager = SimpleTeamManager()
        val red = manager.createTeam("red", "Red", TeamColor.RED)
        val blue = manager.createTeam("blue", "Blue", TeamColor.BLUE)
        val player = UUID.randomUUID()

        manager.assignPlayer(player, red)
        manager.assignPlayer(player, blue)

        assertFalse(red.hasPlayer(player))
        assertTrue(blue.hasPlayer(player))
        assertEquals(blue, manager.getPlayerTeam(player))
    }

    @Test
    fun `eliminatePlayer marks player as eliminated`() {
        val manager = SimpleTeamManager()
        val player = UUID.randomUUID()

        assertFalse(manager.isEliminated(player))

        manager.eliminatePlayer(player)

        assertTrue(manager.isEliminated(player))
    }

    @Test
    fun `getAlivePlayers excludes eliminated players`() {
        val manager = SimpleTeamManager()
        val team = manager.createTeam("red", "Red", TeamColor.RED)
        val alive = UUID.randomUUID()
        val dead = UUID.randomUUID()

        manager.assignPlayer(alive, team)
        manager.assignPlayer(dead, team)
        manager.eliminatePlayer(dead)

        val alivePlayers = manager.getAlivePlayers()
        assertTrue(alivePlayers.contains(alive))
        assertFalse(alivePlayers.contains(dead))
    }
}
