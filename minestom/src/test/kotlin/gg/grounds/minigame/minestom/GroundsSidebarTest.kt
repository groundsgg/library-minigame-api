package gg.grounds.minigame.minestom

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextDecoration
import net.minestom.server.scoreboard.Sidebar

class GroundsSidebarTest {

    private fun GroundsSidebar.ids(): List<String> =
        native.lines.sortedByDescending { it.line }.map { it.id }

    @Test
    fun `an empty frame is the blank and the title`() {
        val sidebar = GroundsSidebar(Component.text("BedWars"))

        assertEquals(listOf(GroundsSidebar.SPACER_ID, GroundsSidebar.TITLE_ID), sidebar.ids())
    }

    @Test
    fun `the header is the wordmark in gold bold`() {
        val sidebar = GroundsSidebar(Component.text("BedWars"))

        val header = sidebar.native.title
        assertEquals(GroundsSidebar.GOLD, header.color())
        assertTrue(header.hasDecoration(TextDecoration.BOLD))
        assertEquals(listOf(Component.text("grounds.gg")), header.children())
    }

    @Test
    fun `the header leads with the signet once the chat font is ready`() {
        var ready = false
        val sidebar = GroundsSidebar(Component.text("BedWars")) { ready }

        ready = true
        sidebar.setLines(listOf(Component.text("a")))

        assertEquals(
            listOf(GroundsSidebar.SIGNET, Component.space(), Component.text("grounds.gg")),
            sidebar.native.title.children(),
        )
        assertEquals(NamedTextColor.WHITE, GroundsSidebar.SIGNET.color())
        assertEquals(
            TextDecoration.State.FALSE,
            GroundsSidebar.SIGNET.decoration(TextDecoration.BOLD),
        )
    }

    @Test
    fun `the title line keeps its own colour and falls back to the primary text colour`() {
        val sidebar = GroundsSidebar(Component.text("BedWars", NamedTextColor.RED))

        val shown = sidebar.native.getLine(GroundsSidebar.TITLE_ID)!!.content
        assertEquals(GroundsSidebar.TEXT_PRIMARY, shown.color())
        assertEquals(listOf(Component.text("BedWars", NamedTextColor.RED)), shown.children())
    }

    @Test
    fun `an empty title omits the title line`() {
        val sidebar = GroundsSidebar(Component.empty())
        assertEquals(listOf(GroundsSidebar.SPACER_ID), sidebar.ids())

        sidebar.title = Component.text("Lobby")
        assertEquals(listOf(GroundsSidebar.SPACER_ID, GroundsSidebar.TITLE_ID), sidebar.ids())

        sidebar.title = Component.text("")
        assertEquals(listOf(GroundsSidebar.SPACER_ID), sidebar.ids())
    }

    @Test
    fun `the match id line shows the short id in the secondary colour`() {
        val sidebar = GroundsSidebar(Component.text("Game"))
        assertNull(sidebar.native.getLine(GroundsSidebar.MATCH_ID_ID))

        sidebar.matchId = "3f9a1c2e-0b7d-4c1a-9e2f-5d6c7b8a9f01"
        sidebar.setLines(listOf(Component.text("a")))

        assertEquals(
            Component.text("#3f9a1c2e", GroundsSidebar.TEXT_SECONDARY),
            sidebar.native.getLine(GroundsSidebar.MATCH_ID_ID)!!.content,
        )
        assertEquals(
            listOf(
                GroundsSidebar.SPACER_ID,
                GroundsSidebar.TITLE_ID,
                GroundsSidebar.MATCH_ID_ID,
                GroundsSidebar.lineId(0),
            ),
            sidebar.ids(),
        )

        sidebar.matchId = null
        assertNull(sidebar.native.getLine(GroundsSidebar.MATCH_ID_ID))
    }

    @Test
    fun `game lines follow the frame lines in order`() {
        val sidebar = GroundsSidebar(Component.text("Game"))

        sidebar.setLines(List(3) { Component.text("line $it") })

        assertEquals(
            listOf(
                GroundsSidebar.SPACER_ID,
                GroundsSidebar.TITLE_ID,
                GroundsSidebar.lineId(0),
                GroundsSidebar.lineId(1),
                GroundsSidebar.lineId(2),
            ),
            sidebar.ids(),
        )
    }

    @Test
    fun `the frame holds twelve game lines and rejects more`() {
        val sidebar = GroundsSidebar(Component.text("Game"))
        sidebar.matchId = "3f9a1c2e"

        sidebar.setLines(List(GroundsSidebar.MAX_LINES) { Component.text("line $it") })
        assertEquals(15, sidebar.native.lines.size)
        assertEquals(GroundsSidebar.lineId(GroundsSidebar.MAX_LINES - 1), sidebar.ids().last())

        assertFailsWith<IllegalArgumentException> {
            sidebar.setLines(List(GroundsSidebar.MAX_LINES + 1) { Component.text("line $it") })
        }
    }

    @Test
    fun `updates keep line ids and only touch changed lines`() {
        val sidebar = GroundsSidebar(Component.text("Game"))
        sidebar.setLines(listOf(Component.text("a"), Component.text("b"), Component.text("c")))
        val before = sidebar.native.lines.associateBy { it.id }

        sidebar.setLines(listOf(Component.text("a"), Component.text("B")))

        assertEquals(listOf(Component.text("a"), Component.text("B")), sidebar.lines())
        val after = sidebar.native.lines.associateBy { it.id }
        // Same line objects: nothing was removed and re-created, which is what flickers.
        assertSame(before.getValue(GroundsSidebar.lineId(0)), after[GroundsSidebar.lineId(0)])
        assertSame(before.getValue(GroundsSidebar.lineId(1)), after[GroundsSidebar.lineId(1)])
        assertTrue(GroundsSidebar.lineId(2) !in after)
        assertSame(before.getValue(GroundsSidebar.TITLE_ID), after[GroundsSidebar.TITLE_ID])
    }

    @Test
    fun `every line hides its score number`() {
        val sidebar = GroundsSidebar(Component.text("Game"))
        sidebar.matchId = "3f9a1c2e"
        sidebar.setLines(listOf(Component.text("a"), Component.empty()))

        sidebar.native.lines.forEach {
            assertEquals(Sidebar.NumberFormat.blank(), it.numberFormat(), it.id)
        }
    }

    @Test
    fun `rows draw the label in the secondary and the value in the primary text colour`() {
        val row = GroundsSidebar.row("Kills", "3")

        val (label, space, value) = row.children()
        assertEquals(GroundsSidebar.TEXT_SECONDARY, label.color())
        assertEquals(listOf(Component.text("Kills")), label.children())
        assertEquals(Component.space(), space)
        assertEquals(GroundsSidebar.TEXT_PRIMARY, value.color())
        assertEquals(listOf(Component.text("3")), value.children())
    }

    @Test
    fun `a line keeps its own colour`() {
        val sidebar = GroundsSidebar(Component.text("Game"))
        val red = Component.text("Red", NamedTextColor.RED)

        sidebar.setRows(listOf(Component.text("Team") to red))

        val shown = sidebar.native.getLine(GroundsSidebar.lineId(0))!!.content
        assertEquals(GroundsSidebar.TEXT_PRIMARY, shown.color())
        assertEquals(GroundsSidebar.row(Component.text("Team"), red), shown.children().single())
    }

    @Test
    fun `a closed frame ignores updates`() {
        val sidebar = GroundsSidebar(Component.text("Game"))
        sidebar.close()

        sidebar.setLines(listOf(Component.text("late")))
        sidebar.title = Component.text("Other")

        assertEquals(emptyList(), sidebar.lines())
        assertEquals(
            listOf(Component.text("Game")),
            sidebar.native.getLine(GroundsSidebar.TITLE_ID)!!.content.children(),
        )
    }
}
