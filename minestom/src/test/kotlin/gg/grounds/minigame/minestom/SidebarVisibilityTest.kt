package gg.grounds.minigame.minestom

import java.net.InetSocketAddress
import java.net.SocketAddress
import java.util.UUID
import kotlin.test.*
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.TextComponent
import net.kyori.adventure.text.format.TextColor
import net.minestom.server.MinecraftServer
import net.minestom.server.entity.Player
import net.minestom.server.network.packet.server.SendablePacket
import net.minestom.server.network.player.GameProfile
import net.minestom.server.network.player.PlayerConnection

class SidebarVisibilityTest {
    companion object {
        init {
            MinecraftServer.init()
        }
    }

    private class Connection : PlayerConnection() {
        val packets = mutableListOf<SendablePacket>()

        override fun sendPacket(packet: SendablePacket) {
            packets += packet
        }

        override fun getRemoteAddress(): SocketAddress = InetSocketAddress(0)
    }

    private fun player(id: UUID = UUID.randomUUID()) =
        Player(Connection(), GameProfile(id, "SidebarTest", emptyList()))

    private fun text(c: Component): String =
        (c as? TextComponent)?.content().orEmpty() + c.children().joinToString("") { text(it) }

    private fun presentation(value: String) =
        SidebarPresentation(
            Component.empty(),
            listOf("RANG", "COINS", "FREUNDE").map {
                SidebarSection(Component.text(it), Component.text(value), TextColor.color(0xffffff))
            },
        )

    @Test
    fun `lobby hides immediately stays hidden during redraw and restores current content`() {
        val player = player()
        assertTrue(SidebarVisibility.isVisible(player))
        val frame = BrandedSidebar.create(player) { true }
        frame.render(presentation("old"))
        assertTrue(player in frame.native.viewers)
        SidebarVisibility.setVisible(player, false)
        assertFalse(player in frame.native.viewers)
        frame.render(presentation("latest"))
        assertFalse(player in frame.native.viewers)
        SidebarVisibility.setVisible(player, true)
        assertTrue(player in frame.native.viewers)
        assertTrue(frame.native.lines.any { text(it.content).contains("latest") })
        frame.close()
        SidebarVisibility.setVisible(player, false)
        SidebarVisibility.setVisible(player, true)
        assertTrue(frame.native.viewers.isEmpty(), "Closed frames must never be resurrected")
    }

    @Test
    fun `game stays hidden through rows timers font readiness and match id changes`() {
        val player = player()
        SidebarVisibility.setVisible(player, false)
        val frame = GameSidebar.create(player, Component.text("Duel"), GameSidebarIcon.SWORDS)
        frame.setRows(
            listOf(
                GameSidebarRow(
                    GameSidebarIcon.PLAYERS,
                    Component.text("Players"),
                    Component.text("2"),
                )
            )
        )
        frame.timer = Component.text("00:30")
        frame.matchId = "match"
        frame.refresh()
        assertTrue(frame.native.viewers.isEmpty())
        player.setTag(SidebarReadiness.READY, true)
        frame.timer = Component.text("00:29")
        frame.refresh()
        assertTrue(frame.native.viewers.isEmpty())
        SidebarVisibility.setVisible(player, true)
        assertTrue(player in frame.native.viewers)
        assertTrue(frame.native.lines.any { text(it.content).contains("00:29") })
        assertTrue(frame.native.lines.any { text(it.content).contains("match") })
        frame.close()
    }

    @Test
    fun `replacement game frame inherits hidden preference and old close cannot affect it`() {
        val player = player()
        val old = GameSidebar.create(player, Component.text("Before"), GameSidebarIcon.BED)
        SidebarVisibility.setVisible(player, false)
        val current = GameSidebar.create(player, Component.text("After"), GameSidebarIcon.SWORDS)
        assertTrue(old.native.viewers.isEmpty())
        assertTrue(current.native.viewers.isEmpty())
        SidebarVisibility.setVisible(player, true)
        old.close()
        old.refresh()
        assertTrue(old.native.viewers.isEmpty())
        assertTrue(player in current.native.viewers)
        current.close()
    }

    @Test
    fun `a new concrete connection never inherits the prior connection state`() {
        val id = UUID.randomUUID()
        val old = player(id)
        val current = player(id)
        SidebarVisibility.setVisible(old, false)
        assertTrue(SidebarVisibility.isVisible(current))
        assertFalse(SidebarVisibility.isVisible(old))
        val currentFrame =
            GameSidebar.create(current, Component.text("Current"), GameSidebarIcon.BED)
        SidebarVisibility.setVisible(old, true)
        SidebarVisibility.setVisible(old, false)
        assertTrue(current in currentFrame.native.viewers)
        currentFrame.close()
    }
}
