package gg.grounds.minigame.minestom

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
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
    fun `an empty frame is the two blanks and the footer`() {
        val sidebar = GroundsSidebar(Component.text("SurvivalGames"))

        assertEquals(
            listOf(
                GroundsSidebar.PAD_TOP_ID,
                GroundsSidebar.PAD_BOTTOM_ID,
                GroundsSidebar.FOOTER_ID,
            ),
            sidebar.ids(),
        )
        assertEquals(
            Component.text("grounds.gg", GroundsSidebar.ACCENT_DEEP),
            sidebar.native.getLine(GroundsSidebar.FOOTER_ID)!!.content,
        )
    }

    @Test
    fun `the line under the title shows the match short id in the faint colour`() {
        val sidebar = GroundsSidebar(Component.text("Game"))
        assertEquals(Component.empty(), sidebar.native.getLine(GroundsSidebar.PAD_TOP_ID)!!.content)

        sidebar.matchId = "3f9a1c2e-0b7d-4c1a-9e2f-5d6c7b8a9f01"

        assertEquals(
            Component.text("#3f9a1c2e", GroundsSidebar.TEXT_FAINT),
            sidebar.native.getLine(GroundsSidebar.PAD_TOP_ID)!!.content,
        )
        assertEquals(GroundsSidebar.PAD_TOP_ID, sidebar.ids().first())

        sidebar.matchId = null
        assertEquals(Component.empty(), sidebar.native.getLine(GroundsSidebar.PAD_TOP_ID)!!.content)
    }

    @Test
    fun `the title is the game name in accent-deep bold`() {
        val sidebar = GroundsSidebar(Component.text("SurvivalGames"))

        val title = sidebar.native.title
        assertEquals(GroundsSidebar.ACCENT_DEEP, title.color())
        assertTrue(title.hasDecoration(TextDecoration.BOLD))
        assertEquals(listOf(Component.text("SurvivalGames")), title.children())
    }

    @Test
    fun `game lines sit between the blanks in order`() {
        val sidebar = GroundsSidebar(Component.text("Game"))

        sidebar.setLines(List(3) { Component.text("line $it") })

        assertEquals(
            listOf(
                GroundsSidebar.PAD_TOP_ID,
                GroundsSidebar.lineId(0),
                GroundsSidebar.lineId(1),
                GroundsSidebar.lineId(2),
                GroundsSidebar.PAD_BOTTOM_ID,
                GroundsSidebar.FOOTER_ID,
            ),
            sidebar.ids(),
        )
    }

    @Test
    fun `the frame holds twelve game lines and rejects more`() {
        val sidebar = GroundsSidebar(Component.text("Game"))

        sidebar.setLines(List(GroundsSidebar.MAX_LINES) { Component.text("line $it") })
        assertEquals(15, sidebar.native.lines.size)
        assertEquals(GroundsSidebar.FOOTER_ID, sidebar.ids().last())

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
        assertSame(before.getValue(GroundsSidebar.FOOTER_ID), after[GroundsSidebar.FOOTER_ID])
    }

    @Test
    fun `every line hides its score number`() {
        val sidebar = GroundsSidebar(Component.text("Game"))
        sidebar.setLines(listOf(Component.text("a"), Component.empty()))

        sidebar.native.lines.forEach {
            assertEquals(Sidebar.NumberFormat.blank(), it.numberFormat(), it.id)
        }
    }

    @Test
    fun `rows draw the label faint and the value in the body colour`() {
        val row = GroundsSidebar.row("Kills", "3")

        val (label, space, value) = row.children()
        assertEquals(GroundsSidebar.TEXT_FAINT, label.color())
        assertEquals(listOf(Component.text("Kills")), label.children())
        assertEquals(Component.space(), space)
        assertEquals(GroundsSidebar.TEXT, value.color())
        assertEquals(listOf(Component.text("3")), value.children())
    }

    @Test
    fun `a line keeps its own colour`() {
        val sidebar = GroundsSidebar(Component.text("Game"))
        val red = Component.text("Red", NamedTextColor.RED)

        sidebar.setRows(listOf(Component.text("Team") to red))

        val shown = sidebar.native.getLine(GroundsSidebar.lineId(0))!!.content
        assertEquals(GroundsSidebar.TEXT, shown.color())
        assertEquals(GroundsSidebar.row(Component.text("Team"), red), shown.children().single())
    }

    @Test
    fun `a closed frame ignores updates`() {
        val sidebar = GroundsSidebar(Component.text("Game"))
        sidebar.close()

        sidebar.setLines(listOf(Component.text("late")))
        sidebar.title = Component.text("Other")

        assertEquals(emptyList(), sidebar.lines())
        assertEquals(listOf(Component.text("Game")), sidebar.native.title.children())
    }
}
