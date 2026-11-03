package gg.grounds.hud

import net.kyori.adventure.key.Key
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.ShadowColor
import net.kyori.adventure.text.format.TextColor
import net.kyori.adventure.text.format.TextDecoration

data class HudRun(val text: String, val rgb: Int, val bold: Boolean = false)

/** Inter-run spacing in logical pixels; use zero when runs contain their own spaces. */
data class HudPill @JvmOverloads constructor(
    val runs: List<HudRun>,
    val runGap: Int = HudMetrics.layout("runGap"),
)

/** Pure component composition, usable on Velocity and backends without a Minestom dependency. */
object HudPills {
    private val font = Key.key("grounds", "hud")
    private val defaultFont = Key.key("minecraft", "default")
    private const val PADDING = 3

    private fun textWidth(pill: HudPill): Int =
        pill.runs.sumOf { HudMetrics.width(it.text, it.bold) } +
            maxOf(0, pill.runs.size - 1) * pill.runGap

    fun width(pill: HudPill): Int = maxOf(0, textWidth(pill) - 1) + 2 * PADDING

    fun render(pills: List<HudPill>, gapPx: Int = 8): Component =
        Component.textOfChildren(
            *pills
                .flatMapIndexed { i, pill ->
                    if (i == 0) listOf(renderPill(pill))
                    else listOf(Component.text(space(gapPx)).font(font), renderPill(pill))
                }
                .toTypedArray()
        )

    /** Override exists only for the legacy single-run API's historical font width contract. */
    fun renderPill(pill: HudPill, legacyTextWidth: Int? = null): Component {
        val textWidth = legacyTextWidth ?: textWidth(pill)
        val width = maxOf(0, textWidth - 1) + 2 * PADDING
        val slices = buildString {
            append('\uE200').append(space(-1))
            repeat(width - 4) { append('\uE201').append(space(-1)) }
            append('\uE202').append(space(-1))
        }
        val runs =
            pill.runs.flatMapIndexed { i, run ->
                val c =
                    Component.text(run.text, TextColor.color(run.rgb))
                        .decoration(TextDecoration.BOLD, run.bold)
                val styled =
                    if (legacyTextWidth != null) c
                    else
                        c.font(defaultFont)
                            .decoration(TextDecoration.ITALIC, false)
                            .decoration(TextDecoration.OBFUSCATED, false)
                            .decoration(TextDecoration.UNDERLINED, false)
                            .decoration(TextDecoration.STRIKETHROUGH, false)
                if (i == 0) listOf(styled)
                else listOf(Component.text(space(pill.runGap)).font(font), styled)
            }
        val text =
            if (runs.size == 1) runs.single() else Component.textOfChildren(*runs.toTypedArray())
        return Component.textOfChildren(
            Component.text(slices, TextColor.color(0x181D20))
                .font(font)
                .shadowColor(ShadowColor.none()),
            Component.text(space(PADDING - width)).font(font),
            text,
            Component.text(space(width - PADDING - textWidth)).font(font),
        )
    }

    fun space(px: Int): String {
        require(px in -2047..2047) { "offset $px is outside the hud font's space ladder" }
        val magnitude = kotlin.math.abs(px)
        return buildString {
            for (i in 10 downTo 0) if (magnitude and (1 shl i) != 0)
                appendCodePoint(0xE210 + 2 * i + if (px < 0) 1 else 0)
        }
    }
}
