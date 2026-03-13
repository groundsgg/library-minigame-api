package gg.grounds.minigame.team

import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SimpleTeamTest {

    @Test
    fun `addPlayer and hasPlayer`() {
        val team = SimpleTeam("red", "Red", TeamColor.RED)
        val player = UUID.randomUUID()

        assertFalse(team.hasPlayer(player))

        team.addPlayer(player)

        assertTrue(team.hasPlayer(player))
    }

    @Test
    fun `removePlayer removes player from team`() {
        val team = SimpleTeam("red", "Red", TeamColor.RED)
        val player = UUID.randomUUID()

        team.addPlayer(player)
        team.removePlayer(player)

        assertFalse(team.hasPlayer(player))
        assertEquals(0, team.size())
    }

    @Test
    fun `getPlayers returns snapshot`() {
        val team = SimpleTeam("red", "Red", TeamColor.RED)
        val p1 = UUID.randomUUID()
        val p2 = UUID.randomUUID()

        team.addPlayer(p1)
        team.addPlayer(p2)

        val players = team.getPlayers()
        assertEquals(2, players.size)
        assertTrue(players.contains(p1))
        assertTrue(players.contains(p2))
    }

    @Test
    fun `size reflects current player count`() {
        val team = SimpleTeam("red", "Red", TeamColor.RED)

        assertEquals(0, team.size())

        team.addPlayer(UUID.randomUUID())
        assertEquals(1, team.size())

        team.addPlayer(UUID.randomUUID())
        assertEquals(2, team.size())
    }

    @Test
    fun `displayName uses team color`() {
        val team = SimpleTeam("red", "Red Team", TeamColor.RED)
        val display = team.displayName()

        assertEquals("Red Team", (display as net.kyori.adventure.text.TextComponent).content())
    }

    @Test
    fun `displayName defaults to white when no color`() {
        val team = SimpleTeam("custom", "Custom Team")
        val display = team.displayName()
        val textComponent = display as net.kyori.adventure.text.TextComponent

        assertEquals("Custom Team", textComponent.content())
        assertEquals(net.kyori.adventure.text.format.NamedTextColor.WHITE, textComponent.color())
    }
}
