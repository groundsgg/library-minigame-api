package gg.grounds.minigame.minestom

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.TextComponent
import net.kyori.adventure.text.format.TextColor

class BrandedSidebarTest {
    private val color = TextColor.color(0xDDA16F)

    private fun presentation(value: String = "Admin") =
        SidebarPresentation(
            Component.empty(),
            listOf(
                SidebarSection(
                    Component.text("RANG"),
                    Component.text(value),
                    color,
                    SidebarIcon.RANK,
                ),
                SidebarSection(
                    Component.text("COINS"),
                    Component.text("1.240"),
                    color,
                    SidebarIcon.COINS,
                ),
                SidebarSection(Component.text("FREUNDE"), null, color, SidebarIcon.FRIENDS),
            ),
        )

    private fun text(c: Component): String =
        (if (c is TextComponent) c.content() else "") + c.children().joinToString("") { text(it) }

    @Test
    fun `three sections keep eleven rows without match and stable native line identities`() {
        val sidebar = BrandedSidebar { true }
        sidebar.render(presentation())
        assertEquals(11, sidebar.native.lines.size)
        val rank = sidebar.native.getLine("grounds-branded-2")!!
        sidebar.render(presentation("Moderator"))
        assertSame(rank, sidebar.native.getLine("grounds-branded-2"))
        assertTrue(text(sidebar.native.getLine("grounds-branded-1")!!.content).contains("RANG"))
        assertTrue(text(sidebar.native.getLine("grounds-branded-8")!!.content).contains("—"))
        sidebar.close()
        sidebar.close()
    }

    @Test
    fun `confirmed sections leave one empty row between the information pairs`() {
        val sidebar = BrandedSidebar { true }
        sidebar.render(presentation())
        assertTrue(text(sidebar.native.getLine("grounds-branded-4")!!.content).contains("COINS"))
        assertTrue(text(sidebar.native.getLine("grounds-branded-7")!!.content).contains("FREUNDE"))
        assertTrue(
            text(sidebar.native.getLine("grounds-branded-10")!!.content).contains("grounds.gg")
        )
        assertTrue(text(sidebar.native.getLine("grounds-branded-0")!!.content).contains('\uE306'))
        assertTrue(text(sidebar.native.getLine("grounds-branded-9")!!.content).contains('\uE307'))
    }

    @Test
    fun `icons have a fixed column and labels align with their values`() {
        val sidebar = BrandedSidebar { true }
        sidebar.render(presentation())
        val labelParts = sidebar.native.getLine("grounds-branded-1")!!.content.children()
        assertTrue(text(sidebar.native.getLine("grounds-branded-1")!!.content).contains('\uE303'))
        val labelStart = labelParts.take(3).sumOf { SidebarFontLayout.width(it) }
        assertEquals(24, labelStart)
        val valueParts = sidebar.native.getLine("grounds-branded-2")!!.content.children()
        assertEquals(24, SidebarFontLayout.width(valueParts.first()))
    }

    @Test
    fun `optional match row is removed and domain moves up when cleared`() {
        val sidebar = BrandedSidebar { true }
        sidebar.render(presentation().copy(matchId = "3f9a1c2e-1234-1234-1234-123456789012"))
        assertEquals(12, sidebar.native.lines.size)
        assertTrue(
            text(sidebar.native.getLine("grounds-branded-10")!!.content).contains("#3f9a1c2e")
        )
        assertTrue(
            text(sidebar.native.getLine("grounds-branded-11")!!.content).contains("grounds.gg")
        )
        val rank = sidebar.native.getLine("grounds-branded-2")!!
        sidebar.render(presentation().copy(matchId = "   "))
        assertEquals(11, sidebar.native.lines.size)
        assertEquals(null, sidebar.native.getLine("grounds-branded-11"))
        assertTrue(
            text(sidebar.native.getLine("grounds-branded-10")!!.content).contains("grounds.gg")
        )
        assertSame(rank, sidebar.native.getLine("grounds-branded-2"))
        sidebar.render(presentation().copy(matchId = "next"))
        assertEquals(12, sidebar.native.lines.size)
        assertTrue(
            text(sidebar.native.getLine("grounds-branded-11")!!.content).contains("grounds.gg")
        )
    }

    @Test
    fun `native own player head replaces crown without changing the row width`() {
        val head =
            net.kyori.adventure.text.`object`.ObjectContents.playerHead(
                java.util.UUID.fromString("11111111-2222-3333-4444-555555555555")
            )
        assertEquals(8, SidebarFontLayout.width(Component.`object`(head)))
        val base = presentation()
        val sidebar = BrandedSidebar { true }
        sidebar.render(
            base.copy(
                sections =
                    base.sections.mapIndexed { i, section ->
                        if (i == 0) section.copy(playerHead = head) else section
                    }
            )
        )
        val rank = sidebar.native.getLine("grounds-branded-1")!!.content
        assertFalse(text(rank).contains('\uE303'))
        assertEquals(106, SidebarFontLayout.width(rank))
    }

    @Test
    fun `new glyphs are absent until readiness and readiness changes redraw header`() {
        var ready = false
        val sidebar = BrandedSidebar { ready }
        sidebar.render(presentation())
        assertFalse(text(sidebar.native.title).any { it.code in 0xE000..0xF8FF })
        ready = true
        sidebar.render(presentation())
        assertTrue(text(sidebar.native.title).contains('\uE300'))
        ready = false
        sidebar.render(presentation())
        assertFalse(text(sidebar.native.title).any { it.code in 0xE000..0xF8FF })
    }

    @Test
    fun `native 26_3 fallback punctuation uses its actual font advances`() {
        // Measured in the original 26.3 client, including the provider's one-pixel advance.
        assertEquals(9, SidebarFontLayout.width(Component.text("—")))
        assertEquals(8, SidebarFontLayout.width(Component.text("…")))
    }

    @Test
    fun `text fallback keeps a constant vanilla space anchor and bounds every component`() {
        val sidebar = BrandedSidebar { false }
        val long = Component.text("W".repeat(100))
        sidebar.render(
            SidebarPresentation(
                long,
                listOf(
                    SidebarSection(long, long, color),
                    SidebarSection(long, Component.text("9".repeat(80)), color),
                    SidebarSection(long, null, color),
                ),
            )
        )
        assertEquals(
            104,
            SidebarFontLayout.width(sidebar.native.getLine("grounds-branded-0")!!.content),
        )
        assertTrue(SidebarFontLayout.width(sidebar.native.title) <= 104)
        sidebar.native.lines.forEach {
            assertTrue(SidebarFontLayout.width(it.content) <= 104)
            assertFalse(text(it.content).any { char -> char.code in 0xE000..0xF8FF })
        }
    }

    @Test
    fun `long translated content cannot expand the fixed width budget`() {
        val sidebar = BrandedSidebar { true }
        sidebar.render(presentation("W".repeat(100)))
        sidebar.native.lines.forEach { assertEquals(106, SidebarFontLayout.width(it.content)) }
        assertEquals(106, SidebarFontLayout.width(sidebar.native.title))
    }
}
