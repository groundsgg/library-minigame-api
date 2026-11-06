package gg.grounds.minigame.minestom

import java.text.Normalizer
import net.kyori.adventure.key.Key
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.ObjectComponent
import net.kyori.adventure.text.TextComponent
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextDecoration
import net.kyori.adventure.text.`object`.PlayerHeadObjectContents

/** Advances shared with grounds:sidebar/tab; unsupported components use a bounded text fallback. */
internal object SidebarFontLayout {
    const val WIDTH = 106 // Minecraft adds four native background pixels: 110px total.
    const val TEXT_INSET = 24
    const val FALLBACK_WIDTH =
        104 // 26 vanilla spaces; no pack-specific glyphs before confirmation.
    private const val ELLIPSIS_ADVANCE = 8
    val FONT: Key = Key.key("grounds", "sidebar")
    private val FOOTER = Key.key("grounds", "sidebar_footer")
    private val DEFAULT = Key.key("minecraft", "default")

    fun space(pixels: Int): Component {
        require(pixels in -2047..2047)
        var remaining = kotlin.math.abs(pixels)
        return Component.text(
                buildString {
                    for (i in 10 downTo 0) if (remaining >= 1 shl i) {
                        append((0xE310 + 2 * i + if (pixels < 0) 1 else 0).toChar())
                        remaining -= 1 shl i
                    }
                }
            )
            .font(FONT)
            .decoration(TextDecoration.BOLD, false)
    }

    fun glyph(char: Char): Component =
        Component.text(char.toString(), NamedTextColor.WHITE)
            .font(FONT)
            .decoration(TextDecoration.BOLD, false)

    fun width(component: Component): Int =
        measure(component, DEFAULT, false) ?: error("Unknown font or component")

    private fun measure(component: Component, inheritedFont: Key, inheritedBold: Boolean): Int? {
        if (component is ObjectComponent && component.contents() is PlayerHeadObjectContents) {
            return 8 +
                component.children().sumOf { measure(it, inheritedFont, false) ?: return null }
        }
        val text = component as? TextComponent ?: return null
        val font = text.font() ?: inheritedFont
        val bold =
            when (text.decoration(TextDecoration.BOLD)) {
                TextDecoration.State.TRUE -> true
                TextDecoration.State.FALSE -> false
                else -> inheritedBold
            }
        var width = 0
        for (ch in text.content()) {
            val advance = advance(ch, font) ?: return null
            width += advance + if (bold && advance > 0) 1 else 0
        }
        for (child in component.children()) width += measure(child, font, bold) ?: return null
        return width
    }

    private fun advance(ch: Char, font: Key): Int? {
        if (font.asString() == "grounds:game_sidebar")
            return if (ch in '\uE340'..'\uE347') 9 else null
        val base =
            when (font.asString()) {
                "grounds:sidebar" -> 0xE310
                "grounds:tab" -> 0xE010
                else -> null
            }
        if (base != null) {
            if (ch.code in base..base + 21) {
                val offset = ch.code - base
                return (1 shl (offset / 2)) * if (offset % 2 == 0) 1 else -1
            }
            return when {
                font == FONT && ch == '\uE300' -> 111
                font == FONT && ch == '\uE301' -> 2
                font == FONT && ch == '\uE302' -> 73
                font == FONT && ch in '\uE303'..'\uE305' -> 11
                font == FONT && ch in '\uE306'..'\uE307' -> 91
                font.asString() == "grounds:tab" ->
                    when (ch) {
                        '\uE001',
                        '\uE003' -> 4
                        '\uE002' -> 2
                        else -> null
                    }
                else -> null
            }
        }
        if (font != DEFAULT && font != FOOTER && font.asString() != "grounds:tab_labels")
            return null
        if (ch == '—') return 9
        if (ch == '…') return ELLIPSIS_ADVANCE
        // Measured using the unmodified Minecraft26.3 client font.
        when (ch) {
            '✔' -> return 7
            '✖',
            '✎',
            '⌛' -> return 8
            '⏸' -> return 4
            'ß' -> return 6
            'ì',
            'í' -> return 3
            'î',
            'ï' -> return 4
        }
        // Printable ASCII is already normalized; avoid loading ICU for the first sidebar.
        val ascii =
            if (ch in ' '..'~') ch
            else Normalizer.normalize(ch.toString(), Normalizer.Form.NFD).first()
        if (ascii !in ' '..'~') return null
        if (font.asString() == "grounds:tab_labels")
            return when (ascii) {
                'I',
                ' ',
                '-' -> 4
                '!',
                '.',
                ':' -> 2
                else -> 6
            }
        return when (ascii) {
            ' ' -> 4
            '!',
            '\'',
            '.',
            ',',
            ':',
            ';',
            'i',
            '|' -> 2
            'l',
            '`' -> 3
            'I',
            '[',
            ']',
            't',
            '"',
            '(',
            ')',
            '*',
            '{',
            '}' -> 4
            'f',
            'k',
            '<',
            '>' -> 5
            '@',
            '~' -> 7
            else -> 6
        }
    }

    private fun plain(c: Component): String =
        (c as? TextComponent)?.content().orEmpty() + c.children().joinToString("") { plain(it) }

    fun fit(value: Component, limit: Int): Component {
        val measured = measure(value, DEFAULT, false)
        if (measured != null && measured in 0..limit) return value
        val result = StringBuilder()
        var used = 0
        for (char in plain(value)) {
            val step = advance(char, DEFAULT) ?: continue
            if (used + step + ELLIPSIS_ADVANCE > limit) break
            result.append(char)
            used += step
        }
        return Component.text(
            if (result.isEmpty()) "—" else "$result…",
            value.color() ?: GroundsSidebar.TEXT_PRIMARY,
        )
    }

    /** Force inherited/custom fonts back to vanilla before bounding the text-only presentation. */
    fun fallback(value: Component): Component {
        fun defaultFont(component: Component): Component =
            component.font(DEFAULT).children(component.children().map(::defaultFont))
        return fit(defaultFont(value), FALLBACK_WIDTH)
    }

    fun line(value: Component, x: Int = TEXT_INSET): Component {
        val fitted = fit(value, WIDTH - x)
        return Component.empty()
            .append(space(x))
            .append(fitted)
            .append(space(WIDTH - x - width(fitted)))
    }

    fun centered(value: Component): Component {
        val fitted = fit(value, WIDTH)
        val w = width(fitted)
        val left = (WIDTH - w) / 2
        return Component.empty().append(space(left)).append(fitted).append(space(WIDTH - left - w))
    }

    fun footer(value: Component): Component {
        fun shifted(c: Component): Component = c.font(FOOTER).children(c.children().map(::shifted))
        return centered(shifted(value))
    }

    fun separator(bottom: Boolean = false): Component =
        Component.empty()
            .append(space(8))
            .append(glyph(if (bottom) '\uE307' else '\uE306').color(GroundsSidebar.TEXT_SECONDARY))
            .append(space(7))

    fun header(caption: Component): Component {
        val capLeft = (WIDTH - 110) / 2
        val logoLeft = (WIDTH - 72) / 2
        return Component.empty()
            .append(space(capLeft))
            .append(glyph('\uE300'))
            .append(space(logoLeft - capLeft - 111))
            .append(glyph('\uE302'))
            .append(space(-(logoLeft + 73)))
            .append(centered(caption))
    }
}
