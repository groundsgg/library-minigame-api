package gg.grounds.minigame.minestom

import net.kyori.adventure.key.Key
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextColor
import net.kyori.adventure.text.format.TextDecoration
import net.minestom.server.entity.Player
import net.minestom.server.scoreboard.Sidebar as MinestomNativeSidebar
import net.minestom.server.tag.Tag

/**
 * The Grounds sidebar frame, shared by every game and the lobby.
 *
 * ```
 * [G] grounds.gg       <- sidebar title: signet and wordmark, gold bold
 *                      <- blank
 * BedWars              <- title, text.primary unless it has a colour; omitted when empty
 * #3f9a1c2e            <- match short id, text.secondary; omitted without a match
 * Map Ruins            <- the game's lines
 * Kills 3
 * ```
 *
 * A game only fills the body. The frame owns the header, the padding, the title and match id lines
 * and the scoreboard mechanics: score numbers are hidden, and every line keeps the same id for as
 * long as it exists, so [setLines] only sends packets for lines whose text actually changed and
 * nothing flickers.
 *
 * The match id line carries the match's short id, the first 8 characters of its match id.
 * service-match keeps it unique, so a player can read it off for a report, and prism and the map
 * page resolve it to the match.
 *
 * The Grounds G signet comes from the resource pack, so the header only shows it once plugin-chat
 * has confirmed the pack's chat font for this player. Readiness is checked again on every update,
 * so the signet appears with the next change after the pack loads.
 *
 * One instance per player, because Minestom's sidebar shows the same lines to all of its viewers.
 * That is what lets values and translations differ between players: render each player's lines in
 * their locale and set them on their own sidebar.
 */
class GroundsSidebar
internal constructor(title: Component, private val signetReady: () -> Boolean = { false }) {
    private var signetShown = signetReady()
    internal val native = MinestomNativeSidebar(header(signetShown))
    private val contents = mutableListOf<Component>()
    private var viewer: Player? = null
    private var closed = false

    init {
        native.createLine(nativeLine(SPACER_ID, Component.empty(), SPACER_SCORE))
        if (title != Component.empty()) {
            native.createLine(nativeLine(TITLE_ID, body(title), TITLE_SCORE))
        }
    }

    /**
     * The game name, the first line under the header. Text without a colour of its own is drawn in
     * text.primary; [Component.empty] omits the line, e.g. in the lobby.
     */
    var title: Component = title
        @Synchronized
        set(value) {
            if (closed || value == field) return
            val shown = field != Component.empty()
            field = value
            syncSignet()
            when {
                value == Component.empty() -> native.removeLine(TITLE_ID)
                shown -> native.updateLineContent(TITLE_ID, body(value))
                else -> native.createLine(nativeLine(TITLE_ID, body(value), TITLE_SCORE))
            }
        }

    /**
     * The match this sidebar belongs to, as service-match issued it; the line under the title shows
     * its short id. Null omits that line, e.g. in the lobby.
     */
    var matchId: String? = null
        @Synchronized
        set(value) {
            if (closed || value == field) return
            val shown = field != null
            field = value
            syncSignet()
            when {
                value == null -> native.removeLine(MATCH_ID_ID)
                shown -> native.updateLineContent(MATCH_ID_ID, matchIdLine(value))
                else ->
                    native.createLine(nativeLine(MATCH_ID_ID, matchIdLine(value), MATCH_ID_SCORE))
            }
        }

    /** The game's lines currently shown, top to bottom, as they were passed in. */
    @Synchronized fun lines(): List<Component> = contents.toList()

    /**
     * Replaces the game's lines, top to bottom. Text without a colour of its own is drawn in
     * text.primary; an empty component is a blank line.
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
        syncSignet()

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

    // No event fires when plugin-chat sets its tag, so every update asks again.
    private fun syncSignet() {
        val ready = signetReady()
        if (ready == signetShown) return
        signetShown = ready
        native.setTitle(header(ready))
    }

    companion object {
        /**
         * Most lines a game can set: the 15 a sidebar can hold, less the blank, the title and the
         * match id line.
         */
        const val MAX_LINES: Int = 12

        // The Grounds Minecraft Mini-CD, as in library-i18n's gg.grounds.i18n.SystemMessageColors.
        // Copied rather than depended on: that would put library-i18n on every game's classpath at
        // whatever version this library picked, and its Palette's MiniMessage tags would need
        // MiniMessage at runtime. Keep in sync with the Mini-CD's text.primary, text.secondary and
        // gold.primary.
        internal val TEXT_PRIMARY: TextColor = TextColor.color(0xF3F0EA)
        internal val TEXT_SECONDARY: TextColor = TextColor.color(0xC1B9AA)
        internal val GOLD: TextColor = TextColor.color(0xE7B84B)

        internal const val SPACER_ID = "grounds-spacer"
        internal const val TITLE_ID = "grounds-title"
        internal const val MATCH_ID_ID = "grounds-match-id"

        // Higher scores sit higher. Each frame line has a fixed score, so it keeps its place
        // whether or not the lines around it are shown, and the game's lines take the scores below.
        private const val SPACER_SCORE = MAX_LINES + 3
        private const val TITLE_SCORE = MAX_LINES + 2
        private const val MATCH_ID_SCORE = MAX_LINES + 1

        /** How many leading characters of a match id make its short id, as service-match has it. */
        internal const val SHORT_ID_LENGTH = 8

        /** The Grounds G in the resource pack's chat font, 8 px high. */
        internal val SIGNET: Component =
            Component.text("\uE100", NamedTextColor.WHITE)
                .font(Key.key("grounds", "chat"))
                // A bold bitmap glyph is drawn twice, 1 px apart.
                .decoration(TextDecoration.BOLD, false)

        // Set by plugin-chat once the proxy confirmed the player's resource pack. Read by name, so
        // this library needs no dependency on plugin-chat.
        private val CHAT_FONT_READY: Tag<Boolean> = Tag.Boolean("grounds:chat-font-ready")

        /** Creates a frame titled [title] and shows it to [player]. Null omits the title line. */
        @JvmStatic
        fun create(player: Player, title: Component?): GroundsSidebar =
            GroundsSidebar(title ?: Component.empty(), chatFontReady(player)).also {
                it.show(player)
            }

        /** Creates a frame titled [title] and shows it to [player]. Empty omits the title line. */
        @JvmStatic
        fun create(player: Player, title: String): GroundsSidebar =
            create(player, Component.text(title))

        /** Creates a frame titled [title] for the match [matchId] and shows it to [player]. */
        @JvmStatic
        fun create(player: Player, title: Component, matchId: String): GroundsSidebar =
            GroundsSidebar(title, chatFontReady(player)).also {
                it.matchId = matchId
                it.show(player)
            }

        /** Creates a frame titled [title] for the match [matchId] and shows it to [player]. */
        @JvmStatic
        fun create(player: Player, title: String, matchId: String): GroundsSidebar =
            create(player, Component.text(title), matchId)

        /**
         * One `label value` line: the label in text.secondary, the value in text.primary. Either
         * keeps a colour it already has.
         */
        @JvmStatic
        fun row(label: Component, value: Component): Component =
            Component.textOfChildren(
                Component.textOfChildren(label).color(TEXT_SECONDARY),
                Component.space(),
                Component.textOfChildren(value).color(TEXT_PRIMARY),
            )

        /** One `label value` line from plain text. */
        @JvmStatic
        fun row(label: String, value: String): Component =
            row(Component.text(label), Component.text(value))

        private fun chatFontReady(player: Player): () -> Boolean = {
            player.getTag(CHAT_FONT_READY) == true
        }

        internal fun lineId(index: Int): String = "grounds-line-$index"

        internal fun lineScore(index: Int): Int = MAX_LINES - index

        internal fun header(signet: Boolean): Component {
            val wordmark = Component.text("grounds.gg")
            return Component.textOfChildren(
                    *if (signet) arrayOf(SIGNET, Component.space(), wordmark) else arrayOf(wordmark)
                )
                .color(GOLD)
                .decorate(TextDecoration.BOLD)
        }

        internal fun matchIdLine(matchId: String): Component =
            Component.text("#" + matchId.take(SHORT_ID_LENGTH), TEXT_SECONDARY)

        private fun body(text: Component): Component =
            Component.textOfChildren(text).color(TEXT_PRIMARY)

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
