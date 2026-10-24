package gg.grounds.minigame.minestom

import gg.grounds.minigame.minestom.GroundsBossBar.Segment
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import net.kyori.adventure.bossbar.BossBar
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.TextComponent
import net.kyori.adventure.text.format.ShadowColor
import net.kyori.adventure.text.format.TextColor
import net.kyori.adventure.text.format.TextDecoration

class GroundsBossBarTest {

    private val lobby = TextColor.color(0xD8C7A0)

    /** Pixels the cursor moves over [text], given as hud spaces only. */
    private fun offset(text: String): Int =
        text.codePoints().toArray().sumOf {
            val step = 1 shl ((it - 0xE210) / 2)
            if ((it - 0xE210) % 2 == 0) step else -step
        }

    /** Pixels a run of pill slices advances, each slice width plus 1 and its -1 space. */
    private fun sliceAdvance(slices: String): Int =
        slices.sumOf {
            when (it) {
                GroundsBossBar.PILL_LEFT,
                GroundsBossBar.PILL_RIGHT -> 3
                GroundsBossBar.PILL_MIDDLE -> 2
                else -> offset(it.toString())
            }
        }

    @Test
    fun `the default font table follows vanilla advances`() {
        assertEquals(4 * 6, DefaultFontAdvances.width("Abcä"))
        assertEquals(2 + 3 + 4 + 5 + 4, DefaultFontAdvances.width("ilt< "))
        assertEquals(2 * 8 + 4 * 3 + 5 * 3, DefaultFontAdvances.width("!.,:;|'iI[]fk>"))
        assertEquals(6 + 4 + 6, DefaultFontAdvances.width("a a", bold = true) - 3)
        assertEquals(6, DefaultFontAdvances.width("♥"))
    }

    @Test
    fun `spaces decompose into the power of two ladder`() {
        assertEquals("", GroundsBossBar.space(0))
        assertEquals("\uE210", GroundsBossBar.space(1))
        assertEquals("\uE211", GroundsBossBar.space(-1))
        assertEquals("\uE214\uE210", GroundsBossBar.space(5))
        assertEquals("\uE215\uE211", GroundsBossBar.space(-5))
        listOf(-2047, -300, -6, 7, 1024, 2047).forEach {
            assertEquals(it, offset(GroundsBossBar.space(it)), "$it")
        }
    }

    @Test
    fun `a pill is the text's ink plus padding on both sides`() {
        // "Bonbonsuche": 11 letters of 6 px advance, so 65 px of ink.
        assertEquals(
            65 + 2 * GroundsBossBar.PADDING,
            GroundsBossBar.pillWidth(Segment("Bonbonsuche")),
        )
        assertEquals(2 * GroundsBossBar.PADDING, GroundsBossBar.pillWidth(Segment("")))
    }

    @Test
    fun `a pill draws its slices, steps back and centres the text`() {
        val segment = Segment("0/5 gefunden", lobby)
        val width = GroundsBossBar.pillWidth(segment)

        val (slices, back, text, forward) = GroundsBossBar.pill(segment).children()
        slices as TextComponent
        assertEquals(GroundsBossBar.FONT, slices.font())
        assertEquals(GroundsBossBar.STONE_DEEP, slices.color())
        assertEquals(ShadowColor.none(), slices.shadowColor())
        assertEquals(width - 4, slices.content().count { it == GroundsBossBar.PILL_MIDDLE })
        assertEquals(width, sliceAdvance(slices.content()))

        assertEquals(GroundsBossBar.PADDING - width, offset((back as TextComponent).content()))
        assertEquals(
            Component.text("0/5 gefunden", lobby).decoration(TextDecoration.BOLD, false),
            text,
        )
        // The pill ends where the slices did.
        assertEquals(
            width,
            GroundsBossBar.PADDING +
                DefaultFontAdvances.width("0/5 gefunden") +
                offset((forward as TextComponent).content()),
        )
    }

    @Test
    fun `segments sit side by side with a gap between pills`() {
        val first = Segment("Bonbonsuche", lobby, bold = true)
        val second = Segment("0/5 gefunden")

        val parts = GroundsBossBar.render(listOf(first, second)).children()

        assertEquals(
            listOf(
                GroundsBossBar.pill(first),
                Component.text(GroundsBossBar.space(GroundsBossBar.GAP)).font(GroundsBossBar.FONT),
                GroundsBossBar.pill(second),
            ),
            parts,
        )
    }

    @Test
    fun `the bar is text only and only renames when the segments change`() {
        val bossBar = GroundsBossBar(listOf(Segment("Bonbonsuche")))
        assertEquals(0f, bossBar.bar.progress())
        assertEquals(BossBar.Color.WHITE, bossBar.bar.color())
        assertEquals(BossBar.Overlay.PROGRESS, bossBar.bar.overlay())

        val name = bossBar.bar.name()
        bossBar.segments = listOf(Segment("Bonbonsuche"))
        assertSame(name, bossBar.bar.name())

        bossBar.segments = listOf(Segment("Bonbonsuche"), Segment("1/5 gefunden"))
        assertEquals(GroundsBossBar.render(bossBar.segments), bossBar.bar.name())
    }

    @Test
    fun `a closed bar ignores updates`() {
        val bossBar = GroundsBossBar(listOf(Segment("a")))
        bossBar.close()

        bossBar.segments = listOf(Segment("b"))

        assertEquals(GroundsBossBar.render(listOf(Segment("a"))), bossBar.bar.name())
    }
}
