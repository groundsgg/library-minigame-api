package gg.grounds.minigame.minestom

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextColor
import net.kyori.adventure.text.format.TextDecoration
import net.minestom.server.entity.Player
import net.minestom.server.scoreboard.Sidebar as MinestomNativeSidebar

/**
 * The Grounds sidebar frame, shared by every game and the lobby.
 *
 * ```
 * SurvivalGames        <- title, accent-deep bold
 * #3f9a1c2e            <- match short id, faint; blank without a match
 * Map Ruins            <- the game's lines
 * Kills 3
 *                      <- blank
 * grounds.gg           <- footer, accent-deep
 * ```
 *
 * A game only fills the middle. The frame owns the title style, the padding, the footer and the
 * scoreboard mechanics: score numbers are hidden, and every line keeps the same id for as long as
 * it exists, so [setLines] only sends packets for lines whose text actually changed and nothing
 * flickers.
 *
 * The line under the title carries the match's short id, the first 8 characters of its match id.
 * service-match keeps it unique, so a player can read it off for a report, and prism and the map
 * page resolve it to the match.
 *
 * One instance per player, because Minestom's sidebar shows the same lines to all of its viewers.
 * That is what lets values and translations differ between players: render each player's lines in
 * their locale and set them on their own sidebar.
 */
class GroundsSidebar internal constructor(title: Component) {
    internal val native = MinestomNativeSidebar(frameTitle(title))
    private val contents = mutableListOf<Component>()
    private var viewer: Player? = null
    private var closed = false

    init {
        native.createLine(nativeLine(PAD_TOP_ID, Component.empty(), PAD_TOP_SCORE))
        native.createLine(nativeLine(PAD_BOTTOM_ID, Component.empty(), PAD_BOTTOM_SCORE))
        native.createLine(nativeLine(FOOTER_ID, FOOTER, FOOTER_SCORE))
    }

    /** The game name above the lines, drawn in accent-deep bold. */
    var title: Component = title
        @Synchronized
        set(value) {
            if (closed || value == field) return
            field = value
            native.setTitle(frameTitle(value))
        }

    /**
     * The match this sidebar belongs to, as service-match issued it; the line under the title shows
     * its short id. Null leaves that line blank, e.g. in the lobby.
     */
    var matchId: String? = null
        @Synchronized
        set(value) {
            if (closed || value == field) return
            field = value
            native.updateLineContent(PAD_TOP_ID, matchIdLine(value))
        }

    /** The game's lines currently shown, top to bottom, as they were passed in. */
    @Synchronized fun lines(): List<Component> = contents.toList()

    /**
     * Replaces the game's lines, top to bottom. Text without a colour of its own is drawn in the
     * body colour; an empty component is a blank line.
     *
     * Lines are compared with what is already shown, so only changed, added or removed lines cost a
     * packet. Calling this every tick with the same content sends nothing.
     *
     * @throws IllegalArgumentException if there are more than [MAX_LINES] lines
     */
    @Synchronized
    fun setLines(lines: List<Component>) {
        require(lines.size <= MAX_LINES) {
            "the sidebar frame holds at most $MAX_LINES lines, got ${lines.size}"
        }
        if (closed) return

        lines.forEachIndexed { index, text ->
            when {
                index >= contents.size -> {
                    contents.add(text)
                    native.createLine(nativeLine(lineId(index), body(text), lineScore(index)))
                }
                contents[index] != text -> {
                    contents[index] = text
                    native.updateLineContent(lineId(index), body(text))
                }
            }
        }
        while (contents.size > lines.size) {
            contents.removeAt(contents.lastIndex)
            native.removeLine(lineId(contents.size))
        }
    }

    /** Replaces the game's lines with [rows], one `label value` line each. */
    fun setRows(rows: List<Pair<Component, Component>>) {
        setLines(rows.map { (label, value) -> row(label, value) })
    }

    /** Hides the sidebar from its player. Further updates are ignored. */
    @Synchronized
    fun close() {
        if (closed) return
        closed = true
        viewer?.let { native.removeViewer(it) }
        viewer = null
    }

    private fun show(player: Player) {
        viewer = player
        native.addViewer(player)
    }

    companion object {
        /**
         * Most lines a game can set: the 15 a sidebar can hold, less the two blanks and the footer.
         */
        const val MAX_LINES: Int = 12

        // The Grounds palette (dark set), as in library-i18n's gg.grounds.i18n.Palette. Copied
        // rather
        // than depended on: that would put library-i18n on every game's classpath at whatever
        // version
        // this library picked, and Palette's MiniMessage tags would need MiniMessage at runtime.
        // Keep in sync with Palette.TEXT, Palette.TEXT_FAINT and Palette.ACCENT_DEEP.
        internal val TEXT: TextColor = TextColor.color(0xf3f0ea)
        internal val TEXT_FAINT: TextColor = TextColor.color(0xbcb4ad)
        internal val ACCENT_DEEP: TextColor = TextColor.color(0x38b4ab)

        internal const val PAD_TOP_ID = "grounds-pad-top"
        internal const val PAD_BOTTOM_ID = "grounds-pad-bottom"
        internal const val FOOTER_ID = "grounds-footer"

        // Higher scores sit higher. The game's lines take the scores between the two pads, so the
        // bottom pad and footer stay below them however many there are.
        private const val PAD_TOP_SCORE = MAX_LINES + 2
        private const val PAD_BOTTOM_SCORE = 1
        private const val FOOTER_SCORE = 0

        private val FOOTER: Component = Component.text("grounds.gg", ACCENT_DEEP)

        /** How many leading characters of a match id make its short id, as service-match has it. */
        internal const val SHORT_ID_LENGTH = 8

        /** Creates a frame titled [title] and shows it to [player]. */
        @JvmStatic
        fun create(player: Player, title: Component): GroundsSidebar =
            GroundsSidebar(title).also { it.show(player) }

        /** Creates a frame titled [title] and shows it to [player]. */
        @JvmStatic
        fun create(player: Player, title: String): GroundsSidebar =
            create(player, Component.text(title))

        /** Creates a frame titled [title] for the match [matchId] and shows it to [player]. */
        @JvmStatic
        fun create(player: Player, title: Component, matchId: String): GroundsSidebar =
            GroundsSidebar(title).also {
                it.matchId = matchId
                it.show(player)
            }

        /** Creates a frame titled [title] for the match [matchId] and shows it to [player]. */
        @JvmStatic
        fun create(player: Player, title: String, matchId: String): GroundsSidebar =
            create(player, Component.text(title), matchId)

        /**
         * One `label value` line: the label in the faint colour, the value in the body colour.
         * Either keeps a colour it already has.
         */
        @JvmStatic
        fun row(label: Component, value: Component): Component =
            Component.textOfChildren(
                Component.textOfChildren(label).color(TEXT_FAINT),
                Component.space(),
                Component.textOfChildren(value).color(TEXT),
            )

        /** One `label value` line from plain text. */
        @JvmStatic
        fun row(label: String, value: String): Component =
            row(Component.text(label), Component.text(value))

        internal fun lineId(index: Int): String = "grounds-line-$index"

        internal fun lineScore(index: Int): Int = PAD_TOP_SCORE - 1 - index

        private fun frameTitle(title: Component): Component =
            Component.textOfChildren(title).color(ACCENT_DEEP).decorate(TextDecoration.BOLD)

        internal fun matchIdLine(matchId: String?): Component =
            if (matchId == null) Component.empty()
            else Component.text("#" + matchId.take(SHORT_ID_LENGTH), TEXT_FAINT)

        private fun body(text: Component): Component = Component.textOfChildren(text).color(TEXT)

        // blank(): vanilla otherwise paints each score as a red number down the right-hand edge.
        private fun nativeLine(id: String, content: Component, score: Int) =
            MinestomNativeSidebar.ScoreboardLine(
                id,
                content,
                score,
                MinestomNativeSidebar.NumberFormat.blank(),
            )
    }
}
