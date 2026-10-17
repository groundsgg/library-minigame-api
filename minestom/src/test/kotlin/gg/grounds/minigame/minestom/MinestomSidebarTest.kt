package gg.grounds.minigame.minestom

import kotlin.test.Test
import kotlin.test.assertEquals
import net.kyori.adventure.text.Component
import net.minestom.server.scoreboard.Sidebar

class MinestomSidebarTest {

    @Test
    fun `every line hides its score number`() {
        val sidebar = MinestomSidebar(playerLookup = { null })

        sidebar.setLines(listOf(Component.text("a"), Component.text("b")))
        sidebar.setLine(4, Component.text("e"))

        assertEquals(3, sidebar.native.lines.size)
        sidebar.native.lines.forEach {
            assertEquals(Sidebar.NumberFormat.blank(), it.numberFormat(), it.id)
        }
    }
}

/** Minestom keeps a line's number format private; the tests need to see it. */
internal fun Sidebar.ScoreboardLine.numberFormat(): Sidebar.NumberFormat? =
    Sidebar.ScoreboardLine::class
        .java
        .getDeclaredField("numberFormat")
        .apply { isAccessible = true }
        .get(this) as Sidebar.NumberFormat?
