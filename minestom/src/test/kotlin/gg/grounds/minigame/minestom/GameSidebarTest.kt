package gg.grounds.minigame.minestom

import java.util.Locale
import kotlin.test.*
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.TextComponent
import net.kyori.adventure.text.format.NamedTextColor

class GameSidebarTest {
    private fun text(c: Component): String =
        (c as? TextComponent)?.content().orEmpty() + c.children().joinToString("") { text(it) }

    private fun lines(s: GameSidebar) =
        s.native.lines.sortedByDescending { it.line }.map { it.content }

    @Test
    fun `eight teams and timer fit thirteen native rows with match footer`() {
        val s = GameSidebar(Component.text("Keystone"), GameSidebarIcon.PROGRESS, { true })
        s.timer = Component.text("04:59")
        s.matchId = "3f9a1c2e-1234-1234-1234-123456789012"
        s.setRows(
            (1..8).map {
                GameSidebarRow(
                    GameSidebarIcon.TEAM,
                    Component.text("Team $it"),
                    Component.text("100%"),
                )
            }
        )
        assertEquals(13, s.native.lines.size)
        assertTrue(lines(s).all { SidebarFontLayout.width(it) == 106 })
        assertTrue(lines(s).any { text(it).contains("04:59") })
        assertTrue(lines(s).any { text(it).contains("Team 8") })
        assertTrue(text(lines(s)[11]).contains("#3f9a1c2e"))
        assertTrue(text(lines(s).last()).contains("grounds.gg"))
    }

    @Test
    fun `removing a match removes its row and keeps unchanged line identity`() {
        val s = GameSidebar(Component.text("BedWars"), GameSidebarIcon.BED, { true })
        s.matchId = "3f9a1c2e"
        s.setRows(
            listOf(GameSidebarRow(GameSidebarIcon.TEAM, Component.text("Red"), Component.text("2")))
        )
        val count = s.native.lines.size
        val header = s.native.getLine("grounds-game-1")!!
        s.matchId = " "
        assertEquals(count - 1, s.native.lines.size)
        assertSame(header, s.native.getLine("grounds-game-1"))
        assertFalse(lines(s).any { text(it).contains("#3f9a1c2e") })
        assertTrue(text(lines(s).last()).contains("grounds.gg"))
        s.close()
        s.close()
    }

    @Test
    fun `unknown pack uses bounded text without custom glyphs and upgrades on readiness`() {
        var ready = false
        val s = GameSidebar(Component.text("SurvivalGames"), GameSidebarIcon.SWORDS, { ready })
        s.matchId = "3f9a1c2e"
        s.setRows(
            listOf(
                GameSidebarRow(GameSidebarIcon.MAP, Component.text("Map"), Component.text("Ruins"))
            )
        )
        assertEquals(15, s.native.lines.size)
        assertFalse(lines(s).any { text(it).any { c -> c in '\uE000'..'\uF8FF' } })
        assertTrue(lines(s).all { SidebarFontLayout.width(it) <= 104 })
        ready = true
        s.refresh()
        assertTrue(s.native.lines.size in 6..13)
        assertTrue(lines(s).all { SidebarFontLayout.width(it) == 106 })
    }

    @Test
    fun `long labels retain the numeric value in a fixed width`() {
        val s = GameSidebar(Component.text("SurvivalGames"), GameSidebarIcon.SWORDS, { true })
        s.setRows(
            listOf(
                GameSidebarRow(
                    GameSidebarIcon.PLAYERS,
                    Component.text("Verbleibende Spieler mit sehr langem Namen"),
                    Component.text("123"),
                )
            )
        )
        assertTrue(lines(s).any { text(it).contains("123") && text(it).contains("…") })
        assertTrue(lines(s).all { SidebarFontLayout.width(it) == 106 })
    }

    @Test
    fun `status symbols and team translations are measured and retained`() {
        val s =
            GameSidebar(
                Component.text("Keystone"),
                GameSidebarIcon.PROGRESS,
                { true },
                { Locale.GERMAN },
            )
        s.setRows(
            listOf(
                GameSidebarRow(
                    GameSidebarIcon.TEAM,
                    Component.translatable("color.minecraft.red").color(NamedTextColor.RED),
                    Component.text("42% ✔"),
                )
            )
        )
        assertTrue(lines(s).any { text(it).contains("Rot") && text(it).contains("42% ✔") })
        assertTrue(lines(s).all { SidebarFontLayout.width(it) == 106 })
    }

    @Test
    fun `too many information rows fail explicitly instead of losing a team`() {
        val s = GameSidebar(Component.text("BedWars"), GameSidebarIcon.BED, { true })
        assertFailsWith<IllegalArgumentException> {
            s.setRows(
                (1..9).map { GameSidebarRow(GameSidebarIcon.TEAM, Component.text("Team $it")) }
            )
        }
    }

    @Test
    fun `a truncated own leaderboard name keeps its underline and value`() {
        val s = GameSidebar(Component.text("GetDown"), GameSidebarIcon.PROGRESS, { true })
        s.setRows(
            listOf(
                GameSidebarRow(
                    GameSidebarIcon.TROPHY,
                    Component.text("LongOwnUsername16")
                        .decorate(net.kyori.adventure.text.format.TextDecoration.UNDERLINED),
                    Component.text("-123"),
                )
            )
        )
        val row = lines(s).single { text(it).contains("-123") }
        fun underlined(c: Component): Boolean =
            c.decoration(net.kyori.adventure.text.format.TextDecoration.UNDERLINED) ==
                net.kyori.adventure.text.format.TextDecoration.State.TRUE ||
                c.children().any(::underlined)
        assertTrue(underlined(row))
        assertEquals(106, SidebarFontLayout.width(row))
    }

    @Test
    fun `fallback retains values after long labels and the own player underline`() {
        val s = GameSidebar(Component.text("SurvivalGames"), GameSidebarIcon.SWORDS, { false })
        s.setRows(
            listOf(
                GameSidebarRow(
                    GameSidebarIcon.PLAYERS,
                    Component.text("Verbleibende Spieler"),
                    Component.text("7"),
                ),
                GameSidebarRow(
                    GameSidebarIcon.PROGRESS,
                    Component.text("Until deathmatch"),
                    Component.text("15:00"),
                ),
                GameSidebarRow(
                    GameSidebarIcon.TROPHY,
                    Component.text("LongOwnUsername16")
                        .decorate(net.kyori.adventure.text.format.TextDecoration.UNDERLINED),
                    Component.text("-123"),
                ),
            )
        )
        assertTrue(lines(s).any { text(it).endsWith("7") })
        assertTrue(lines(s).any { text(it).endsWith("15:00") })
        val own = lines(s).single { text(it).endsWith("-123") }
        fun underlined(c: Component): Boolean =
            c.decoration(net.kyori.adventure.text.format.TextDecoration.UNDERLINED) ==
                net.kyori.adventure.text.format.TextDecoration.State.TRUE ||
                c.children().any(::underlined)
        assertTrue(underlined(own))
        assertTrue(lines(s).all { SidebarFontLayout.width(it) <= 104 })
    }

    @Test
    fun `bold spaces and ellipsis use their native advances`() {
        val bold = net.kyori.adventure.text.format.TextDecoration.BOLD
        assertEquals(19, SidebarFontLayout.width(Component.text("A B").decorate(bold)))
        val clipped = SidebarText.fit(Component.text("W".repeat(20)).decorate(bold), 50)
        assertTrue(SidebarFontLayout.width(clipped) <= 50)
    }

    @Test
    fun `accented latin i uses its native glyph instead of normalized ascii width`() {
        for ((ch, advance) in listOf('ì' to 3, 'í' to 3, 'î' to 4, 'ï' to 4)) {
            assertEquals(advance, SidebarFontLayout.width(Component.text(ch.toString())))
            assertEquals(
                advance + 1,
                SidebarFontLayout.width(
                    Component.text(ch.toString())
                        .decorate(net.kyori.adventure.text.format.TextDecoration.BOLD)
                ),
            )
        }
    }
}
