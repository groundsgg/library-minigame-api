package gg.grounds.minigame.minestom

import net.kyori.adventure.bossbar.BossBar
import net.kyori.adventure.key.Key
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.ShadowColor
import net.kyori.adventure.text.format.TextColor
import net.kyori.adventure.text.format.TextDecoration
import net.minestom.server.entity.Player

/**
 * A text-only boss bar for one player: its [segments] side by side, each on a dark pill.
 *
 * ```
 * [ Bonbonsuche ] [ 0/5 gefunden ]
 * ```
 *
 * The bar is pink, the colour the resource pack reserves for titles and draws transparent, so only
 * the name shows. Each pill is drawn from the `grounds:hud` font's cap and middle slices, tinted
 * stone.deep, with the segment's text centred on top in the default font. Sizing the pill needs the
 * text's width, which is why segments are plain strings rather than components: render translations
 * to a string first.
 */
class GroundsBossBar internal constructor(segments: List<Segment>) {
    internal val bar: BossBar =
        BossBar.bossBar(render(segments), 0f, BossBar.Color.PINK, BossBar.Overlay.PROGRESS)
    private var viewer: Player? = null
    private var closed = false

    /** The pills shown, left to right. Setting the same segments again sends nothing. */
    var segments: List<Segment> = segments
        @Synchronized
        set(value) {
            if (closed || value == field) return
            field = value
            bar.name(render(value))
        }

    /** Hides the bar from its player. Further updates are ignored. */
    @Synchronized
    fun close() {
        if (closed) return
        closed = true
        viewer?.hideBossBar(bar)
        viewer = null
    }

    private fun show(player: Player) {
        viewer = player
        player.showBossBar(bar)
    }

    /** One pill: [text] in [color], which is a Mini-CD text or module colour. */
    data class Segment
    @JvmOverloads
    constructor(
        val text: String,
        val color: TextColor = GroundsSidebar.TEXT_PRIMARY,
        val bold: Boolean = false,
    )

    companion object {
        internal val FONT: Key = Key.key("grounds", "hud")
        internal const val PILL_LEFT = '\uE200'
        internal const val PILL_MIDDLE = '\uE201'
        internal const val PILL_RIGHT = '\uE202'
        private const val CAP_PX = 2

        // Mini-CD stone.deep, the pill fill; see GroundsSidebar for why it is copied.
        internal val STONE_DEEP: TextColor = TextColor.color(0x181D20)

        /** Space between the text's ink and the pill's edge, on either side. */
        internal const val PADDING = 3

        /** Space between two pills. */
        internal const val GAP = 2

        /** Creates a bar of [segments] and shows it to [player]. */
        @JvmStatic
        fun create(player: Player, segments: List<Segment>): GroundsBossBar =
            GroundsBossBar(segments).also { it.show(player) }

        /** Creates a bar of [segments] and shows it to [player]. */
        @JvmStatic
        fun create(player: Player, vararg segments: Segment): GroundsBossBar =
            create(player, segments.toList())

        internal fun render(segments: List<Segment>): Component =
            Component.textOfChildren(
                *segments
                    .flatMapIndexed { index, segment ->
                        if (index == 0) listOf(pill(segment))
                        else listOf(Component.text(space(GAP)).font(FONT), pill(segment))
                    }
                    .toTypedArray()
            )

        /**
         * The pill's width. The text's advance includes the 1 px gap after its last glyph, so the
         * ink is one narrower, and that gap counts towards the right padding.
         */
        internal fun pillWidth(segment: Segment): Int =
            maxOf(DefaultFontAdvances.width(segment.text, segment.bold) - 1, 0) + 2 * PADDING

        /**
         * Every bitmap glyph advances its width plus 1 px, so each slice is followed by a -1 space
         * to butt it against the next; then the cursor steps back over the pill to draw the text.
         */
        internal fun pill(segment: Segment): Component {
            val width = pillWidth(segment)
            val gap = space(-1)
            val slices = buildString {
                append(PILL_LEFT).append(gap)
                repeat(width - 2 * CAP_PX) { append(PILL_MIDDLE).append(gap) }
                append(PILL_RIGHT).append(gap)
            }
            val textWidth = DefaultFontAdvances.width(segment.text, segment.bold)
            return Component.textOfChildren(
                Component.text(slices, STONE_DEEP).font(FONT).shadowColor(ShadowColor.none()),
                Component.text(space(PADDING - width)).font(FONT),
                Component.text(segment.text, segment.color)
                    .decoration(TextDecoration.BOLD, segment.bold),
                Component.text(space(width - PADDING - textWidth)).font(FONT),
            )
        }

        /**
         * The `grounds:hud` space glyphs that move the cursor [px] pixels, negative to the left:
         * `U+E210 + 2i` advances 2^i px and `U+E211 + 2i` advances -2^i px, for i in 0..10.
         */
        internal fun space(px: Int): String {
            require(px in -2047..2047) { "offset $px is outside the hud font's space ladder" }
            val magnitude = if (px < 0) -px else px
            return buildString {
                (10 downTo 0)
                    .filter { magnitude and (1 shl it) != 0 }
                    .forEach { appendCodePoint(0xE210 + 2 * it + if (px < 0) 1 else 0) }
            }
        }
    }
}
