package gg.grounds.minigame.minestom

import java.net.InetSocketAddress
import java.net.SocketAddress
import java.util.Locale
import java.util.UUID
import kotlin.test.*
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.TextComponent
import net.minestom.server.MinecraftServer
import net.minestom.server.entity.Player
import net.minestom.server.network.packet.server.SendablePacket
import net.minestom.server.network.player.GameProfile
import net.minestom.server.network.player.PlayerConnection

class SidebarLocaleTest {
    companion object {
        init {
            MinecraftServer.init()
        }
    }

    private class Connection : PlayerConnection() {
        override fun sendPacket(packet: SendablePacket) {}

        override fun getRemoteAddress(): SocketAddress = InetSocketAddress(0)
    }

    private fun player(id: UUID = UUID.randomUUID()) =
        Player(Connection(), GameProfile(id, "LocaleTest", emptyList())).also {
            it.setLocale(Locale.ENGLISH)
        }

    private fun text(c: Component): String =
        (c as? TextComponent)?.content().orEmpty() + c.children().joinToString("") { text(it) }

    @Test
    fun `stored choice overrides client without overwriting it and auto restores current client`() {
        val p = player()
        val changes = mutableListOf<Locale>()
        val observation =
            SidebarLocale.observe(p, Runnable { changes += SidebarLocale.localeOf(p) })
        SidebarLocale.set(p, "de-DE")
        assertEquals(Locale.GERMANY, SidebarLocale.localeOf(p))
        assertEquals(Locale.ENGLISH, p.locale)
        p.setLocale(Locale.FRENCH)
        SidebarLocale.refresh(p)
        assertEquals(listOf(Locale.GERMANY), changes)
        SidebarLocale.set(p, null)
        assertEquals(Locale.FRENCH, SidebarLocale.localeOf(p))
        p.setLocale(Locale.forLanguageTag("es"))
        SidebarLocale.refresh(p)
        assertEquals(listOf(Locale.GERMANY, Locale.FRENCH, Locale.forLanguageTag("es")), changes)
        observation.close()
        SidebarLocale.set(p, "de")
        assertEquals(3, changes.size)
        assertEquals(Locale.ENGLISH, SidebarLocale.localeOf(player(p.uuid)))
    }

    @Test
    fun `language change rebuilds literal rows immediately while keeping hidden frame and match`() {
        val p = player()
        val frame = GameSidebar.create(p, Component.text("Duel"), GameSidebarIcon.SWORDS)
        var redraws = 0
        val render = Runnable {
            redraws++
            val label = if (SidebarLocale.localeOf(p).language == "de") "Spieler" else "Players"
            frame.setRows(
                listOf(
                    GameSidebarRow(
                        GameSidebarIcon.PLAYERS,
                        Component.text(label),
                        Component.text("2"),
                    )
                )
            )
        }
        frame.onLocaleChange(render)
        render.run()
        frame.matchId = "12345678"
        val line = frame.native.getLine("grounds-game-3")
        SidebarVisibility.setVisible(p, false)
        SidebarLocale.set(p, "de")
        assertEquals(2, redraws)
        assertTrue(frame.native.lines.any { text(it.content).contains("Spieler") })
        assertTrue(frame.native.lines.any { text(it.content).contains("#12345678") })
        assertTrue(frame.native.viewers.isEmpty())
        assertSame(line, frame.native.getLine("grounds-game-3"))
        SidebarVisibility.setVisible(p, true)
        assertTrue(p in frame.native.viewers)
        frame.close()
        SidebarLocale.set(p, "en")
        assertEquals(2, redraws)
        assertTrue(frame.native.viewers.isEmpty())
    }

    @Test
    fun `team color rows retranslate for every supported locale without a game event`() {
        val p = player()
        val frame = GameSidebar.create(p, Component.text("BedWars"), GameSidebarIcon.BED)
        frame.setRows(
            listOf(
                GameSidebarRow(
                    GameSidebarIcon.TEAM,
                    Component.translatable("color.minecraft.red"),
                    Component.text("2 ✔"),
                )
            )
        )
        for ((tag, label) in
            listOf("de" to "Rot", "fr" to "Rouge", "es" to "Rojo", "en" to "Red")) {
            SidebarLocale.set(p, tag)
            assertTrue(
                frame.native.lines.any {
                    text(it.content).contains(label) && text(it.content).contains("2 ✔")
                },
                tag,
            )
        }
        frame.close()
    }
}
