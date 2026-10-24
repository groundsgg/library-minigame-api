package gg.grounds.minigame.minestom

/**
 * Advance widths of vanilla `minecraft:default`, in pixels including the 1 px gap after each glyph.
 * Most ASCII glyphs advance 6; the narrower ones are listed. äöüÄÖÜß and anything unknown advance 6
 * too.
 */
internal object DefaultFontAdvances {
    fun width(text: String, bold: Boolean = false): Int =
        text.sumOf { advance(it) + if (bold) 1 else 0 }

    private fun advance(ch: Char): Int =
        when (ch) {
            'i',
            '!',
            '.',
            ',',
            ':',
            ';',
            '|',
            '\'' -> 2
            'l' -> 3
            'I',
            't',
            '[',
            ']',
            ' ' -> 4
            'f',
            'k',
            '<',
            '>' -> 5
            else -> 6
        }
}
