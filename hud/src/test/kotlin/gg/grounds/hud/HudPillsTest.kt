package gg.grounds.hud

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.TextComponent
import net.kyori.adventure.text.format.TextDecoration

class HudPillsTest {
    @Test
    fun `explicit text spaces preserve the sand separator and exact single surface width`() {
        val pill = HudPill(listOf(HudRun("abc", 0xF3F0EA), HudRun(" • ", 0xC1B9AA), HudRun("example.gg", 0xE7B84B, true)), runGap = 0)
        assertEquals(97, HudPills.width(pill))
        val component = HudPills.renderPill(pill)
        val raw = text(component)
        assertEquals(1, raw.count { it == '\uE200' })
        assertEquals(1, raw.count { it == '\uE202' })
        assertTrue(raw.contains("abc • example.gg"))
        fun nodes(c: Component): List<Component> = listOf(c) + c.children().flatMap(::nodes)
        val separator = nodes(component).filterIsInstance<TextComponent>().single { it.content() == " • " }
        assertEquals(0xC1B9AA, separator.color()?.value())
        assertEquals(TextDecoration.State.FALSE, separator.decoration(TextDecoration.BOLD))
    }

    private fun text(component: Component): String =
        (if (component is TextComponent) component.content() else "") +
            component.children().joinToString("") { text(it) }

    @Test
    fun `one background contains white caption and gold bold address`() {
        val component =
            HudPills.render(
                listOf(
                    HudPill(listOf(HudRun("abc", 0xF3F0EA), HudRun("example.gg", 0xE7B84B, true)))
                )
            )
        val raw = text(component)
        assertEquals(1, raw.count { it == '\uE200' })
        assertEquals(1, raw.count { it == '\uE202' })
        assertTrue(raw.contains("abc"))
        assertTrue(raw.contains("example.gg"))
        fun runs(c: Component): List<Component> = listOf(c) + c.children().flatMap(::runs)
        val address =
            runs(component).filterIsInstance<TextComponent>().single {
                it.content() == "example.gg"
            }
        assertEquals(0xE7B84B, address.color()?.value())
        assertEquals(TextDecoration.State.TRUE, address.decoration(TextDecoration.BOLD))
    }

    @Test
    fun `two announcements have two backgrounds`() {
        val pill = HudPill(listOf(HudRun("abc", 0xF3F0EA)))
        val component = HudPills.render(listOf(pill, pill))
        assertEquals(2, text(component).count { it == '\uE200' })
        assertEquals(3, component.children().size)
        assertEquals(HudPills.space(8), (component.children()[1] as TextComponent).content())
        assertEquals(23, HudPills.width(pill))
    }

    @Test
    fun `metrics are loaded from packaged resource and reject unknown glyphs`() {
        assertEquals(2, HudMetrics.advance('i'.code, false))
        assertEquals(3, HudMetrics.advance('i'.code, true))
        assertEquals(6, HudMetrics.advance('ü'.code, false))
        assertEquals(3, HudMetrics.advance('•'.code, false))
        assertNull(HudMetrics.advance(0x1F680, false))
    }
}
